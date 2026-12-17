package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forge 1.20.1 let other mods add constants to an enum that implements {@code IExtensibleEnum}: the enum declares
 * {@code static E create(String name, args...)} with a placeholder body (it throws "Enum not extended"), and Forge's launch-time
 * transformer filled that body in (build the constant with the enum's {@code (String, int, args...)} constructor, append it to
 * {@code values()} and drop the JDK's enum constant caches). NeoForge 1.21.1 has no such transformer, so the layer does the same for a
 * mod's own extensible enums: each {@code create} whose arguments match a constructor gets a body that calls
 * {@code ExtensibleEnums1201.create} (built on {@code LegacyEnums}), and the {@code $VALUES} array field loses its final flag (written
 * after class init; a final static could be folded into compiled code). A {@code create} without a matching constructor keeps its body.
 */
public final class ExtensibleEnumCreate1201 {
    static final String MARKER = "legacyconnector/v1_20_1/net/minecraftforge/common/IExtensibleEnum";
    static final String FORGE_MARKER = "net/minecraftforge/common/IExtensibleEnum";
    static final String HELPER = "legacyconnector/v1_20_1/ExtensibleEnums1201";
    static final String HELPER_DESC = "(Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Class;[Ljava/lang/Object;)Ljava/lang/Enum;";

    private ExtensibleEnumCreate1201() {}

    public static int apply(ClassNode node) {
        if ((node.access & Opcodes.ACC_ENUM) == 0 || node.interfaces == null
                || !(node.interfaces.contains(MARKER) || node.interfaces.contains(FORGE_MARKER))) return 0;
        String self = "L" + node.name + ";";
        int n = 0;
        for (MethodNode m : new ArrayList<>(node.methods)) {
            if (!m.name.equals("create") || (m.access & Opcodes.ACC_STATIC) == 0 || (m.access & Opcodes.ACC_ABSTRACT) != 0) continue;
            Type[] args = Type.getArgumentTypes(m.desc);
            if (args.length == 0 || !args[0].getDescriptor().equals("Ljava/lang/String;") || !Type.getReturnType(m.desc).getDescriptor().equals(self)) continue;
            StringBuilder ctor = new StringBuilder("(Ljava/lang/String;I");
            for (int i = 1; i < args.length; i++) ctor.append(args[i].getDescriptor());
            String ctorDesc = ctor.append(")V").toString();
            if (node.methods.stream().noneMatch(c -> c.name.equals("<init>") && c.desc.equals(ctorDesc))) continue;
            rewrite(node, m, args);
            n++;
        }
        if (n > 0) {
            String array = "[" + self;
            for (FieldNode f : node.fields) {
                if ((f.access & Opcodes.ACC_STATIC) != 0 && f.desc.equals(array) && ((f.access & Opcodes.ACC_SYNTHETIC) != 0 || f.name.equals("$VALUES"))) {
                    f.access &= ~Opcodes.ACC_FINAL;
                }
            }
        }
        return n;
    }

    /** {@code return (E) ExtensibleEnums1201.create(E.class, name, new Class[] {types...}, new Object[] {boxed args...});} */
    private static void rewrite(ClassNode node, MethodNode m, Type[] args) {
        InsnList code = new InsnList();
        code.add(new LdcInsnNode(Type.getObjectType(node.name)));
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(intConst(args.length - 1));
        code.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Class"));
        for (int i = 1; i < args.length; i++) {
            code.add(new InsnNode(Opcodes.DUP));
            code.add(intConst(i - 1));
            code.add(classConstant(args[i]));
            code.add(new InsnNode(Opcodes.AASTORE));
        }
        code.add(intConst(args.length - 1));
        code.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
        int slot = 1;
        for (int i = 1; i < args.length; i++) {
            code.add(new InsnNode(Opcodes.DUP));
            code.add(intConst(i - 1));
            code.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), slot));
            box(code, args[i]);
            code.add(new InsnNode(Opcodes.AASTORE));
            slot += args[i].getSize();
        }
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "create", HELPER_DESC, false));
        code.add(new TypeInsnNode(Opcodes.CHECKCAST, node.name));
        code.add(new InsnNode(Opcodes.ARETURN));
        m.instructions = code;
        m.tryCatchBlocks = new ArrayList<>();
        m.localVariables = null;
        m.visibleLocalVariableAnnotations = null;
        m.invisibleLocalVariableAnnotations = null;
        m.maxStack = 10;
        m.maxLocals = Math.max(m.maxLocals, slot);
    }

    private static org.objectweb.asm.tree.AbstractInsnNode intConst(int v) {
        return v <= 5 ? new InsnNode(Opcodes.ICONST_0 + v) : new org.objectweb.asm.tree.IntInsnNode(v < 128 ? Opcodes.BIPUSH : Opcodes.SIPUSH, v);
    }

    private static org.objectweb.asm.tree.AbstractInsnNode classConstant(Type t) {
        String box = boxClass(t);
        return box == null ? new LdcInsnNode(t) : new FieldInsnNode(Opcodes.GETSTATIC, box, "TYPE", "Ljava/lang/Class;");
    }

    private static void box(InsnList code, Type t) {
        String box = boxClass(t);
        if (box != null) code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, box, "valueOf", "(" + t.getDescriptor() + ")L" + box + ";", false));
    }

    private static String boxClass(Type t) {
        return switch (t.getSort()) {
            case Type.BOOLEAN -> "java/lang/Boolean";
            case Type.BYTE -> "java/lang/Byte";
            case Type.CHAR -> "java/lang/Character";
            case Type.SHORT -> "java/lang/Short";
            case Type.INT -> "java/lang/Integer";
            case Type.LONG -> "java/lang/Long";
            case Type.FLOAT -> "java/lang/Float";
            case Type.DOUBLE -> "java/lang/Double";
            default -> null;
        };
    }
}
