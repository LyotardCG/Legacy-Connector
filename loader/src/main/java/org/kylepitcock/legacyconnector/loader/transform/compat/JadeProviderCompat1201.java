package org.kylepitcock.legacyconnector.loader.transform.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Bridges the specialized Jade 1.20.1 provider method to Jade 15's erased accessor signature. */
public final class JadeProviderCompat1201 implements Opcodes {
    private static final String TOOLTIP = "snownee/jade/api/ITooltip";
    private static final String ACCESSOR = "snownee/jade/api/Accessor";
    private static final String PLUGIN_CONFIG = "snownee/jade/api/config/IPluginConfig";
    private static final String ENTITY_PROVIDER = "snownee/jade/api/IEntityComponentProvider";
    private static final String ENTITY_ACCESSOR = "snownee/jade/api/EntityAccessor";
    private static final String BLOCK_PROVIDER = "snownee/jade/api/IBlockComponentProvider";
    private static final String BLOCK_ACCESSOR = "snownee/jade/api/BlockAccessor";
    private static final String METHOD = "appendTooltip";
    private static final String BRIDGE_DESC = "(L" + TOOLTIP + ";L" + ACCESSOR + ";L" + PLUGIN_CONFIG + ";)V";

    private JadeProviderCompat1201() {}

    /**
     * Adds the erased {@code Accessor} bridge for a legacy entity or block provider that specializes its parameter. A class that is both providers
     * (one renderer for blocks and entities) gets one bridge that calls the overload matching the accessor it is given.
     */
    public static int apply(ClassNode node) {
        if (node.interfaces == null || (node.access & ACC_INTERFACE) != 0) return 0;
        java.util.List<String> accessors = new java.util.ArrayList<>();
        if (node.interfaces.contains(BLOCK_PROVIDER)) accessors.add(BLOCK_ACCESSOR);
        if (node.interfaces.contains(ENTITY_PROVIDER)) accessors.add(ENTITY_ACCESSOR);
        if (accessors.isEmpty() || declares(node, METHOD, BRIDGE_DESC)) return 0;
        accessors.removeIf(a -> {
            MethodNode m = declared(node, METHOD, specializedDesc(a));
            return m == null || (m.access & (ACC_PUBLIC | ACC_STATIC | ACC_ABSTRACT)) != ACC_PUBLIC;
        });
        if (accessors.isEmpty()) return 0;

        MethodNode bridge = new MethodNode(ACC_PUBLIC | ACC_BRIDGE | ACC_SYNTHETIC, METHOD, BRIDGE_DESC, null, null);
        for (int i = 0; i < accessors.size(); i++) {
            String accessor = accessors.get(i);
            boolean last = i == accessors.size() - 1;
            LabelNode next = last ? null : new LabelNode();
            if (!last) {
                bridge.instructions.add(new VarInsnNode(ALOAD, 2));
                bridge.instructions.add(new TypeInsnNode(INSTANCEOF, accessor));
                bridge.instructions.add(new JumpInsnNode(IFEQ, next));
            }
            bridge.instructions.add(new VarInsnNode(ALOAD, 0));
            bridge.instructions.add(new VarInsnNode(ALOAD, 1));
            bridge.instructions.add(new VarInsnNode(ALOAD, 2));
            bridge.instructions.add(new TypeInsnNode(CHECKCAST, accessor));
            bridge.instructions.add(new VarInsnNode(ALOAD, 3));
            bridge.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, node.name, METHOD, specializedDesc(accessor), false));
            bridge.instructions.add(new InsnNode(RETURN));
            if (!last) {
                bridge.instructions.add(next);
                bridge.instructions.add(new FrameNode(F_SAME, 0, null, 0, null));
            }
        }
        bridge.maxStack = 4;
        bridge.maxLocals = 4;
        node.methods.add(bridge);
        return 1;
    }

    private static String specializedDesc(String accessor) {
        return "(L" + TOOLTIP + ";L" + accessor + ";L" + PLUGIN_CONFIG + ";)V";
    }

    private static boolean declares(ClassNode node, String name, String descriptor) {
        return declared(node, name, descriptor) != null;
    }

    private static MethodNode declared(ClassNode node, String name, String descriptor) {
        for (MethodNode method : node.methods) {
            if (name.equals(method.name) && descriptor.equals(method.desc)) return method;
        }
        return null;
    }
}
