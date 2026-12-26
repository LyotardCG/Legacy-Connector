package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Constants a jar mod wrote into one of Minecraft's enums. Before Forge's {@code EnumHelper} (and for mods that did not use it) a new armour or tool material was a new
 * constant in the mod's own copy of the game class ({@code EnumArmorMaterial.RED}). The layer drops such copies, so every use of the constant read null and the armour got
 * another material's values. The constants are taken from the copy before it is dropped: a generated class of the jar makes them with the arguments the copy gives its
 * constructor, through the same runtime enum extension Forge had ({@code EditedEnums} of the runtime), and the mod's reads of the constants go there.
 * Works on the jar's original names, before any renaming, so the arguments and the readers are translated like the rest of the mod.
 */
public final class EditedEnums {
    /** Start of the generated classes' names (default package, like the classes of these jars). */
    public static final String PREFIX = "EditedEnum_";
    private static final String RUNTIME = "org/kylebeep/legacyconnector/v1_6_4/bridge/EditedEnums";

    private EditedEnums() {}

    /** Whether the real game has the class, and whether its class has the field. */
    public interface Game {
        boolean hasClass(String name);

        boolean hasField(String owner, String name, String desc);
    }

    private record Constant(String field, String name, String constructor, List<AbstractInsnNode> arguments) {}

    /** Adds the generated classes to {@code classes} and points the readers at them; the edited copies stay for the caller to drop. Returns report notes. */
    public static List<String> apply(Map<String, byte[]> classes, Game game) {
        Map<String, String> holders = new HashMap<>(); // "owner.field" to generated class
        Map<String, byte[]> made = new LinkedHashMap<>();
        TreeSet<String> names = new TreeSet<>(), left = new TreeSet<>();
        for (var e : classes.entrySet()) {
            String owner = e.getKey();
            if (!game.hasClass(owner)) continue;
            ClassNode node = new ClassNode();
            try {
                ClassReader r = new ClassReader(e.getValue());
                if (!"java/lang/Enum".equals(r.getSuperName())) continue;
                r.accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            } catch (RuntimeException ex) {
                continue; // unreadable: reported by the translation
            }
            String type = "L" + owner + ";";
            List<Constant> found = new ArrayList<>();
            for (var f : node.fields) {
                if ((f.access & Opcodes.ACC_ENUM) == 0 || !f.desc.equals(type) || game.hasField(owner, f.name, f.desc)) continue;
                Constant c = constant(node, f.name);
                if (c != null) found.add(c);
                else left.add(owner + "." + f.name);
            }
            if (found.isEmpty()) continue;
            String holder = PREFIX + owner.replace('/', '_');
            made.put(holder, holder(holder, owner, found));
            for (Constant c : found) {
                holders.put(owner + "." + c.field, holder);
                names.add(c.name);
            }
        }
        List<String> notes = new ArrayList<>();
        if (!left.isEmpty()) notes.add("Constants a modified Minecraft enum of this jar adds that could not be taken over (null for the mod): " + String.join(", ", left));
        if (made.isEmpty()) return notes;
        for (var e : classes.entrySet()) {
            if (game.hasClass(e.getKey())) continue;
            byte[] changed = redirect(e.getValue(), holders);
            if (changed != null) e.setValue(changed);
        }
        classes.putAll(made);
        notes.add("Added " + names.size() + " constant(s) this jar wrote into Minecraft's enums to the layer's (" + String.join(", ", names.stream().limit(12).toList())
                + (names.size() > 12 ? ", ..." : "") + ")");
        return notes;
    }

    /** The constant's name and the code that pushes its constructor's other arguments, from the enum's static initialiser; null when that is not straight code. */
    private static Constant constant(ClassNode node, String field) {
        MethodNode init = null;
        for (MethodNode m : node.methods) if (m.name.equals("<clinit>")) init = m;
        if (init == null) return null;
        for (AbstractInsnNode i = init.instructions.getFirst(); i != null; i = i.getNext()) {
            if (!(i instanceof FieldInsnNode put) || put.getOpcode() != Opcodes.PUTSTATIC || !put.owner.equals(node.name) || !put.name.equals(field)) continue;
            AbstractInsnNode call = code(put.getPrevious(), false);
            if (!(call instanceof MethodInsnNode ctor) || !ctor.name.equals("<init>") || !ctor.owner.equals(node.name) || !ctor.desc.startsWith("(Ljava/lang/String;I")) return null;
            AbstractInsnNode start = call.getPrevious();
            while (start != null && !(start instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(node.name))) start = start.getPrevious();
            if (start == null) return null;
            AbstractInsnNode dup = code(start.getNext(), true);
            AbstractInsnNode name = dup == null ? null : code(dup.getNext(), true);
            AbstractInsnNode ordinal = name == null ? null : code(name.getNext(), true);
            if (ordinal == null || dup.getOpcode() != Opcodes.DUP || !(name instanceof LdcInsnNode ldc) || !(ldc.cst instanceof String text)) return null;
            List<AbstractInsnNode> arguments = new ArrayList<>();
            for (AbstractInsnNode a = ordinal.getNext(); a != call; a = a.getNext()) {
                if (a instanceof LabelNode || a instanceof LineNumberNode || a instanceof FrameNode) continue;
                if (a instanceof JumpInsnNode || a instanceof VarInsnNode || a instanceof TableSwitchInsnNode || a instanceof LookupSwitchInsnNode) return null;
                if (a instanceof FieldInsnNode f && f.owner.equals(node.name) || a instanceof MethodInsnNode m && m.owner.equals(node.name)) return null; // the copy itself is gone
                arguments.add(a);
            }
            return new Constant(field, text, ctor.desc, arguments);
        }
        return null;
    }

    /** The nearest real instruction from {@code i} on, in the given direction. */
    private static AbstractInsnNode code(AbstractInsnNode i, boolean forward) {
        while (i != null && i.getOpcode() < 0) i = forward ? i.getNext() : i.getPrevious();
        return i;
    }

    private static byte[] holder(String name, String owner, List<Constant> constants) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_5, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER, name, null, "java/lang/Object", null);
        String type = "L" + owner + ";";
        Map<String, String> packers = new LinkedHashMap<>();
        MethodVisitor init = w.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        init.visitCode();
        for (Constant c : constants) {
            w.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL, c.field, type, null, null).visitEnd();
            init.visitLdcInsn(Type.getObjectType(owner));
            init.visitLdcInsn(c.name);
            for (AbstractInsnNode a : c.arguments) a.accept(init);
            Type[] all = Type.getArgumentTypes(c.constructor);
            String packed = Type.getMethodDescriptor(Type.getType(Object[].class), java.util.Arrays.copyOfRange(all, 2, all.length));
            init.visitMethodInsn(Opcodes.INVOKESTATIC, name, packers.computeIfAbsent(packed, k -> "arguments" + packers.size()), packed, false);
            init.visitMethodInsn(Opcodes.INVOKESTATIC, RUNTIME, "add", "(Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/Object;", false);
            init.visitTypeInsn(Opcodes.CHECKCAST, owner);
            init.visitFieldInsn(Opcodes.PUTSTATIC, name, c.field, type);
        }
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        packers.forEach((desc, method) -> packer(w, method, desc));
        w.visitEnd();
        return w.toByteArray();
    }

    /** {@code static Object[] argumentsN(int, int[], ...)}: its parameters in an array, primitives boxed. */
    private static void packer(ClassWriter w, String method, String desc) {
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, method, desc, null, null);
        m.visitCode();
        Type[] types = Type.getArgumentTypes(desc);
        m.visitIntInsn(Opcodes.BIPUSH, types.length);
        m.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
        int slot = 0;
        for (int i = 0; i < types.length; i++) {
            m.visitInsn(Opcodes.DUP);
            m.visitIntInsn(Opcodes.BIPUSH, i);
            m.visitVarInsn(types[i].getOpcode(Opcodes.ILOAD), slot);
            slot += types[i].getSize();
            String box = switch (types[i].getSort()) {
                case Type.BOOLEAN -> "java/lang/Boolean";
                case Type.CHAR -> "java/lang/Character";
                case Type.BYTE -> "java/lang/Byte";
                case Type.SHORT -> "java/lang/Short";
                case Type.INT -> "java/lang/Integer";
                case Type.FLOAT -> "java/lang/Float";
                case Type.LONG -> "java/lang/Long";
                case Type.DOUBLE -> "java/lang/Double";
                default -> null;
            };
            if (box != null) m.visitMethodInsn(Opcodes.INVOKESTATIC, box, "valueOf", "(" + types[i].getDescriptor() + ")L" + box + ";", false);
            m.visitInsn(Opcodes.AASTORE);
        }
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
    }

    /** The class with its reads of the added constants going to the generated classes, or null when it has none. */
    private static byte[] redirect(byte[] bytes, Map<String, String> holders) {
        boolean[] changed = {false};
        ClassWriter w = new ClassWriter(0);
        try {
            new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9, w) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                    return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, desc, signature, exceptions)) {
                        @Override
                        public void visitFieldInsn(int opcode, String owner, String field, String type) {
                            String holder = opcode == Opcodes.GETSTATIC && type.equals("L" + owner + ";") ? holders.get(owner + "." + field) : null;
                            if (holder != null) changed[0] = true;
                            super.visitFieldInsn(opcode, holder != null ? holder : owner, field, type);
                        }
                    };
                }
            }, 0);
        } catch (RuntimeException e) {
            return null; // unreadable: reported by the translation
        }
        return changed[0] ? w.toByteArray() : null;
    }
}
