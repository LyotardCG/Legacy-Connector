package org.kylebeep.legacyconnector.loader.transform;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A {@code @Redirect} of an object the game makes ({@code NEW}) where a mod's handler gives the game an object of its own or else makes the game's: when
 * making its own fails, the game's object is made after all. The handler runs inside the game's code, so its exception is the game's failure (Veil puts its
 * shaders in place of the core shaders while the game loads them: one that could not be made failed the resource reload of every mod). Only a handler
 * that makes the game's object itself, from its own unchanged parameters, is guarded: that call is known to be right.
 */
final class RedirectedNew1201 {
    private static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";

    private RedirectedNew1201() {}

    /** @return the number of handlers guarded */
    static int contain(ClassNode node) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0) return 0;
        List<String> targets = Mixin1201.targetsOf(node);
        if (targets.stream().noneMatch(t -> t.startsWith("net/minecraft/") || t.startsWith("com/mojang/"))) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0 || !redirectsNew(m)) continue;
            MethodInsnNode made = original(m);
            if (made == null || writesParameters(m)) continue;
            guard(node.name, m, made);
            n++;
        }
        return n;
    }

    private static boolean redirectsNew(MethodNode m) {
        for (List<AnnotationNode> l : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                if (a.desc.equals(REDIRECT) && value(a, "at") instanceof AnnotationNode at && "NEW".equals(value(at, "value"))) return true;
            }
        }
        return false;
    }

    private static Object value(AnnotationNode a, String key) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    /** The constructor call in the handler that makes an object of its return type from its first parameters, or null. */
    private static MethodInsnNode original(MethodNode m) {
        Type made = Type.getReturnType(m.desc);
        if (made.getSort() != Type.OBJECT) return null;
        Type[] params = Type.getArgumentTypes(m.desc);
        for (AbstractInsnNode in : m.instructions) {
            if (!(in instanceof MethodInsnNode c) || !c.name.equals("<init>") || !c.owner.equals(made.getInternalName())) continue;
            Type[] args = Type.getArgumentTypes(c.desc);
            if (args.length <= params.length && java.util.Arrays.equals(args, java.util.Arrays.copyOf(params, args.length))) return c;
        }
        return null;
    }

    private static boolean writesParameters(MethodNode m) {
        int end = Type.getArgumentsAndReturnSizes(m.desc) >> 2;
        if ((m.access & Opcodes.ACC_STATIC) != 0) end--;
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof VarInsnNode v && v.getOpcode() >= Opcodes.ISTORE && v.getOpcode() <= Opcodes.ASTORE && v.var < end) return true;
        }
        return false;
    }

    private static void guard(String mixin, MethodNode m, MethodInsnNode made) {
        LabelNode start = new LabelNode(), end = new LabelNode(), handler = new LabelNode();
        m.instructions.insert(start);
        m.instructions.add(end);
        m.instructions.add(handler);
        Type[] params = Type.getArgumentTypes(m.desc);
        boolean instance = (m.access & Opcodes.ACC_STATIC) == 0;
        List<Object> locals = new java.util.ArrayList<>();
        if (instance) locals.add(Opcodes.TOP);   // the mixin's own type is the game class's once merged; nothing below reads it
        for (Type t : params) {
            locals.add(switch (t.getSort()) {
                case Type.BOOLEAN, Type.BYTE, Type.CHAR, Type.SHORT, Type.INT -> Opcodes.INTEGER;
                case Type.FLOAT -> Opcodes.FLOAT;
                case Type.LONG -> Opcodes.LONG;
                case Type.DOUBLE -> Opcodes.DOUBLE;
                default -> t.getInternalName();
            });
        }
        m.instructions.add(new FrameNode(Opcodes.F_FULL, locals.size(), locals.toArray(), 1, new Object[] {"java/lang/Throwable"}));
        m.instructions.add(new LdcInsnNode(mixin + "." + m.name));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SoftLink1201.RUNTIME, "redirectFailed", "(Ljava/lang/Throwable;Ljava/lang/String;)V", false));
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, made.owner));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        int slot = instance ? 1 : 0, size = 2;
        for (Type t : Type.getArgumentTypes(made.desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
            slot += t.getSize();
            size += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, made.owner, "<init>", made.desc, false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        // after the handler's own, which come first
        m.tryCatchBlocks.add(new TryCatchBlockNode(start, end, handler, "java/lang/Throwable"));
        m.maxStack = Math.max(m.maxStack, size);
    }
}
