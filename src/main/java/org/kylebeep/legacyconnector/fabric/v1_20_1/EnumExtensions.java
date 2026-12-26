package org.kylebeep.legacyconnector.fabric.v1_20_1;

import java.util.Locale;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Constants a mod adds to an enum of the game while the enum's class is read, through the constructor 1.20.1 had. Runs in Mixin's class transformer: no game class
 * may be named here.
 */
public final class EnumExtensions {
    private static final Logger LOGGER = LoggerFactory.getLogger("LegacyConnector/Forge1201");
    private static final String NAME = "Ljava/lang/String;", LOCALE = Type.getInternalName(Locale.class);

    private EnumExtensions() {}

    /**
     * Makes sure the enum has a constructor of name, ordinal and those parameters. Where 1.21.1's is another one, a constructor of the old shape is added that
     * calls it: parameters of the same type keep their value, matched from the end; a new number is the ordinal (the network id 1.21.1 gave {@code Pose}, which must
     * be the next free one), a new text the name in lower case (a serialized name), any other new parameter zero or null.
     *
     * @return whether the constants can be added
     */
    public static boolean fit(ClassNode node, Type[] parameters) {
        StringBuilder old = new StringBuilder("(").append(NAME).append('I');
        for (Type t : parameters) old.append(t.getDescriptor());
        String desc = old.append(")V").toString();
        MethodNode best = null;
        int[] from = null;
        int least = Integer.MAX_VALUE;
        for (MethodNode m : node.methods) {
            if (!m.name.equals("<init>") || !m.desc.startsWith("(" + NAME + "I")) continue;
            if (m.desc.equals(desc)) return true;
            Type[] now = Type.getArgumentTypes(m.desc);
            int[] takes = new int[now.length];
            int o = parameters.length - 1, kept = 0;
            for (int n = now.length - 1; n >= 2; n--) {
                takes[n] = -1;
                if (o >= 0 && parameters[o].equals(now[n])) {
                    takes[n] = o--;
                    kept++;
                }
            }
            int differs = now.length - 2 + parameters.length - 2 * kept;
            if (differs >= least) continue;
            least = differs;
            best = m;
            from = takes;
        }
        if (best == null) {
            LOGGER.warn("A mod's constants for {} are left out: 1.21.1's enum has no constructor they could use", node.name.replace('/', '.'));
            return false;
        }
        node.methods.add(bridge(node.name, desc, parameters, best.desc, from));
        LOGGER.info("A mod adds constants to {} through the constructor of 1.20.1, {}; 1.21.1's is {}", node.name.replace('/', '.'), desc, best.desc);
        return true;
    }

    private static MethodNode bridge(String owner, String desc, Type[] parameters, String target, int[] from) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC, "<init>", desc, null, null);
        int[] slot = new int[parameters.length + 1];
        slot[0] = 3;
        for (int i = 0; i < parameters.length; i++) slot[i + 1] = slot[i] + parameters[i].getSize();
        InsnList in = m.instructions;
        in.add(new VarInsnNode(Opcodes.ALOAD, 0));
        in.add(new VarInsnNode(Opcodes.ALOAD, 1));
        in.add(new VarInsnNode(Opcodes.ILOAD, 2));
        Type[] now = Type.getArgumentTypes(target);
        boolean id = false, text = false;
        for (int n = 2; n < now.length; n++) {
            if (from[n] >= 0) in.add(new VarInsnNode(parameters[from[n]].getOpcode(Opcodes.ILOAD), slot[from[n]]));
            else if (now[n].getSort() == Type.INT && !id) {
                in.add(new VarInsnNode(Opcodes.ILOAD, 2));
                id = true;
            } else if (now[n].getDescriptor().equals(NAME) && !text) {
                in.add(new VarInsnNode(Opcodes.ALOAD, 1));
                in.add(new FieldInsnNode(Opcodes.GETSTATIC, LOCALE, "ROOT", "L" + LOCALE + ";"));
                in.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "toLowerCase", "(L" + LOCALE + ";)" + NAME, false));
                text = true;
            } else in.add(new InsnNode(switch (now[n].getSort()) {
                case Type.OBJECT, Type.ARRAY -> Opcodes.ACONST_NULL;
                case Type.LONG -> Opcodes.LCONST_0;
                case Type.FLOAT -> Opcodes.FCONST_0;
                case Type.DOUBLE -> Opcodes.DCONST_0;
                default -> Opcodes.ICONST_0;
            }));
        }
        in.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, owner, "<init>", target, false));
        in.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = (Type.getArgumentsAndReturnSizes(target) >> 2) + 2;
        m.maxLocals = slot[parameters.length];
        return m;
    }
}
