package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;

/**
 * Containment of a 1.20.1 mod's mixin config plugin ({@code IMixinConfigPlugin}). The plugin runs inside Mixin's own bootstrap, before any class of the
 * mod loads: a plugin that probes a class 1.21.1 lacks, reads a Forge-only service or decides on a name it was never meant to see throws there, and the
 * exception takes the game down instead of one config. Every callback of the interface gets a catch-all: the failure is reported once (naming the plugin
 * and the method, {@code MixinTargetCompat.pluginFailed}) and the callback answers what "this mod's mixins do not apply" means:
 * {@code shouldApplyMixin} false, the lists null, the void callbacks nothing.
 */
final class MixinPluginGuard1201 {
    private static final String PLUGIN = "org/spongepowered/asm/mixin/extensibility/IMixinConfigPlugin";
    private static final String COMPAT = "org/kylepitcock/legacyconnector/v1_20_1/migrate/MixinTargetCompat";

    private MixinPluginGuard1201() {}

    /** True for a class the guard applies to: a concrete implementation of the plugin interface. */
    static boolean isPlugin(ClassNode node) {
        return node.interfaces != null && node.interfaces.contains(PLUGIN) && (node.access & Opcodes.ACC_INTERFACE) == 0;
    }

    /** Guards the interface's callbacks that the class itself declares; returns how many were wrapped. */
    static int apply(ClassNode node) {
        if (!isPlugin(node)) return 0;
        int wrapped = 0;
        for (MethodNode m : new ArrayList<>(node.methods)) {
            if ((m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE | Opcodes.ACC_STATIC)) != 0 || m.instructions.size() == 0) continue;
            if (!callback(m.name, m.desc)) continue;
            guard(node, m);
            wrapped++;
        }
        return wrapped;
    }

    private static boolean callback(String name, String desc) {
        return switch (name) {
            case "onLoad", "getRefMapperConfig", "shouldApplyMixin", "acceptTargets", "getMixins", "preApply", "postApply" -> true;
            default -> false;
        };
    }

    private static void guard(ClassNode node, MethodNode m) {
        LabelNode start = new LabelNode();
        LabelNode end = new LabelNode();
        LabelNode handler = new LabelNode();
        m.instructions.insert(start);
        m.instructions.add(end);
        m.instructions.add(handler);
        m.instructions.add(new LdcInsnNode(node.name.replace('/', '.') + "." + m.name));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, COMPAT, "pluginFailed", "(Ljava/lang/Throwable;Ljava/lang/String;)V", false));
        Type ret = Type.getReturnType(m.desc);
        switch (ret.getSort()) {
            case Type.VOID -> m.instructions.add(new InsnNode(Opcodes.RETURN));
            case Type.BOOLEAN -> {
                m.instructions.add(new InsnNode(Opcodes.ICONST_0));
                m.instructions.add(new InsnNode(Opcodes.IRETURN));
            }
            default -> {
                m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
                m.instructions.add(new InsnNode(Opcodes.ARETURN));
            }
        }
        if (m.tryCatchBlocks == null) m.tryCatchBlocks = new ArrayList<>();
        // outermost handler last: the method's own try blocks keep priority
        m.tryCatchBlocks.add(new TryCatchBlockNode(start, end, handler, "java/lang/Throwable"));
        m.maxStack = Math.max(m.maxStack, 2);
    }
}
