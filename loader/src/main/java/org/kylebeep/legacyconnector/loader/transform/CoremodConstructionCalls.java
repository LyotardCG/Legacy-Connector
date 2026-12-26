package org.kylebeep.legacyconnector.loader.transform;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Registrations a mod makes with a class transformer while it is constructed. FML loaded the other mods' classes after that, so a transformer that
 * reads the registrations later (an interface to add to another mod's item) had them all. The layer translates every class before any mod is
 * constructed, so the calls are read from the construction handlers and made ahead of the first class.
 *
 * <p>The handler itself touches the game and cannot run here. Only calls whose meaning does not depend on it are made: static, without a result,
 * every argument a constant, to a class that patches classes itself (one of its methods takes a class node or class bytes). Branches on
 * {@code Loader.isModLoaded("...")} are followed as FML would have answered; at anything else that is not known here the reading stops.
 */
final class CoremodConstructionCalls {
    /** One call: the class (binary name), the method and its constant arguments ({@link String}, {@link Integer}, {@link Long}, {@link Float}, {@link Double}). */
    record Call(String owner, String name, String desc, List<Object> args) {
        /** Makes the call on the class as {@code loader} knows it. */
        void replay(ClassLoader loader) throws ReflectiveOperationException {
            Type[] types = Type.getArgumentTypes(desc);
            Class<?>[] params = new Class<?>[types.length];
            Object[] values = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                Object v = args.get(i);
                switch (types[i].getSort()) {
                    case Type.BOOLEAN -> { params[i] = boolean.class; values[i] = (Integer) v != 0; }
                    case Type.INT -> { params[i] = int.class; values[i] = v; }
                    case Type.LONG -> { params[i] = long.class; values[i] = v; }
                    case Type.FLOAT -> { params[i] = float.class; values[i] = v; }
                    case Type.DOUBLE -> { params[i] = double.class; values[i] = v; }
                    default -> { params[i] = String.class; values[i] = v; }
                }
            }
            var method = Class.forName(owner, true, loader).getDeclaredMethod(name, params);
            method.setAccessible(true);
            method.invoke(null, values);
        }
    }

    /** A value the reader does not know. */
    private static final Object UNKNOWN = new Object();
    private static final int MAX_STEPS = 10_000;

    private CoremodConstructionCalls() {}

    /**
     * The calls of a jar's {@code @Mod} classes.
     *
     * @param mainClasses internal names of the jar's {@code @Mod} classes
     * @param modIds the ids FML's loader would have listed
     * @param classBytes the original file of a mod class by internal name, null when there is none
     */
    static List<Call> of(Path jar, Collection<String> mainClasses, Set<String> modIds, Function<String, byte[]> classBytes) throws IOException {
        List<Call> calls = new ArrayList<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (String main : mainClasses) {
                var entry = main == null ? null : zip.getEntry(main + ".class");
                if (entry == null) continue;
                try (InputStream in = zip.getInputStream(entry)) {
                    calls.addAll(read(in.readAllBytes(), modIds, classBytes));
                }
            }
        }
        return calls;
    }

    static List<Call> read(byte[] modClass, Set<String> modIds, Function<String, byte[]> classBytes) {
        ClassNode node = new ClassNode();
        new ClassReader(modClass).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        List<Call> calls = new ArrayList<>();
        for (MethodNode m : node.methods) {
            Type[] params = Type.getArgumentTypes(m.desc);
            if (params.length == 1 && params[0].getDescriptor().endsWith("/FMLConstructionEvent;")) walk(m, modIds, classBytes, calls);
        }
        return calls;
    }

    private static void walk(MethodNode m, Set<String> modIds, Function<String, byte[]> classBytes, List<Call> calls) {
        Deque<Object> stack = new ArrayDeque<>();
        AbstractInsnNode insn = m.instructions.getFirst();
        for (int step = 0; insn != null && step < MAX_STEPS; step++) {
            AbstractInsnNode next = insn.getNext();
            int op = insn.getOpcode();
            if (op < 0 || op == Opcodes.NOP) {
                // a label or line
            } else if (op == Opcodes.ALOAD || op == Opcodes.GETSTATIC || op == Opcodes.ACONST_NULL) {
                stack.push(UNKNOWN);
            } else if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) {
                stack.push(op - Opcodes.ICONST_0);
            } else if (op == Opcodes.LCONST_0 || op == Opcodes.LCONST_1) {
                stack.push((long) (op - Opcodes.LCONST_0));
            } else if (op >= Opcodes.FCONST_0 && op <= Opcodes.FCONST_2) {
                stack.push((float) (op - Opcodes.FCONST_0));
            } else if (op == Opcodes.DCONST_0 || op == Opcodes.DCONST_1) {
                stack.push((double) (op - Opcodes.DCONST_0));
            } else if (op == Opcodes.BIPUSH || op == Opcodes.SIPUSH) {
                stack.push(((IntInsnNode) insn).operand);
            } else if (insn instanceof LdcInsnNode ldc) {
                stack.push(ldc.cst instanceof Type || ldc.cst instanceof org.objectweb.asm.Handle ? UNKNOWN : ldc.cst);
            } else if (op == Opcodes.POP && !stack.isEmpty()) {
                stack.pop();
            } else if (op == Opcodes.CHECKCAST) {
                // the value stays
            } else if (op == Opcodes.GOTO) {
                next = target(insn);
            } else if ((op == Opcodes.IFEQ || op == Opcodes.IFNE) && !stack.isEmpty()) {
                if (!(stack.pop() instanceof Integer known)) return;
                if ((known == 0) == (op == Opcodes.IFEQ)) next = target(insn);
            } else if (insn instanceof MethodInsnNode call) {
                if (!call(call, stack, modIds, classBytes, calls)) return;
            } else {
                return; // the end, or something this reader does not follow
            }
            insn = next;
        }
    }

    private static LabelNode target(AbstractInsnNode jump) {
        return ((JumpInsnNode) jump).label;
    }

    private static boolean call(MethodInsnNode mi, Deque<Object> stack, Set<String> modIds, Function<String, byte[]> classBytes, List<Call> calls) {
        Type[] types = Type.getArgumentTypes(mi.desc);
        boolean isStatic = mi.getOpcode() == Opcodes.INVOKESTATIC;
        if (stack.size() < types.length + (isStatic ? 0 : 1)) return false;
        Object[] args = new Object[types.length];
        boolean constant = types.length > 0;
        for (int i = types.length - 1; i >= 0; i--) {
            args[i] = stack.pop();
            constant &= fits(types[i], args[i]);
        }
        if (!isStatic) stack.pop();
        if (Type.getReturnType(mi.desc) != Type.VOID_TYPE) {
            boolean asksForMod = isStatic && constant && mi.name.equals("isModLoaded") && mi.desc.equals("(Ljava/lang/String;)Z") && mi.owner.endsWith("/fml/common/Loader");
            stack.push(asksForMod ? (Object) (modIds.contains((String) args[0]) ? 1 : 0) : UNKNOWN);
        } else if (isStatic && constant && patchesClasses(classBytes.apply(mi.owner))) {
            calls.add(new Call(mi.owner.replace('/', '.'), mi.name, mi.desc, List.of(args)));
        }
        return true;
    }

    private static boolean fits(Type type, Object value) {
        return switch (type.getSort()) {
            case Type.BOOLEAN, Type.INT -> value instanceof Integer;
            case Type.LONG -> value instanceof Long;
            case Type.FLOAT -> value instanceof Float;
            case Type.DOUBLE -> value instanceof Double;
            default -> type.getDescriptor().equals("Ljava/lang/String;") && value instanceof String;
        };
    }

    /** Whether a method of the class takes a class node, a class visitor or class bytes: its static state is a transformer's. */
    static boolean patchesClasses(byte[] bytes) {
        if (bytes == null) return false;
        boolean[] found = new boolean[1];
        new ClassReader(bytes).accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM9) {
            @Override
            public org.objectweb.asm.MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                for (Type t : Type.getArgumentTypes(desc)) {
                    String d = t.getDescriptor();
                    if (d.equals("[B") || d.endsWith("/objectweb/asm/tree/ClassNode;") || d.endsWith("/objectweb/asm/ClassVisitor;")) found[0] = true;
                }
                return null;
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return found[0];
    }
}
