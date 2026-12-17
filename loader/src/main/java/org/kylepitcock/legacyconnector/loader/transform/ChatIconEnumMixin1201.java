package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * An enum mixin adding a chat icon ({@code GuiMessageTag.Icon}) through a constructor {@code @Invoker}. The 1.20.1 constructor took the icon's place on
 * the chat tag texture ({@code name, ordinal, u, v, width, height}); 1.21.1 takes a sprite ({@code name, ordinal, sprite, width, height}). The invoker is
 * re-declared with the 1.21.1 shape and each call in the mixin turned into it: u and v are dropped, a vanilla chat icon sprite stands in for the texture
 * place (a mod that draws its icon itself, from an injection into {@code Icon.draw}, still draws its own). Without it the constant was never added and
 * the mod's own {@code Icon.valueOf} of it failed the chat component's static initializer, which stopped the game at startup.
 */
final class ChatIconEnumMixin1201 implements Opcodes {
    static final String ICON = "net/minecraft/client/GuiMessageTag$Icon";
    private static final String OLD_ARGS = "(Ljava/lang/String;IIIII)";
    private static final String NEW_ARGS = "(Ljava/lang/String;ILnet/minecraft/resources/ResourceLocation;II)";
    private static final String RL = "net/minecraft/resources/ResourceLocation";
    /** The vanilla sprite the icon falls back to (the "modified" chat icon, same size class). */
    static final String SPRITE = "icon/chat_modified";

    private ChatIconEnumMixin1201() {}

    /** Number of invokers re-declared (0 when the mixin is not such a chat icon mixin, or 1.21.1 lacks the expected constructor). */
    static int apply(ClassNode node, java.util.List<String> targets) {
        if (targets.size() != 1 || !ICON.equals(targets.get(0))) return 0;
        McMembers1201.Members host = McMembers1201.get(ICON);
        if (host == null || !host.methods().contains("<init>" + NEW_ARGS + "V") || host.methods().contains("<init>" + OLD_ARGS + "V")) return 0;
        String oldDesc = OLD_ARGS + "L" + ICON + ";";
        String newDesc = NEW_ARGS + "L" + ICON + ";";
        int changed = 0;
        for (MethodNode m : node.methods) {
            if (!oldDesc.equals(m.desc) || !isConstructorInvoker(m)) continue;
            String invoker = m.name;
            m.desc = newDesc;
            changed++;
            for (MethodNode caller : node.methods) rewriteCalls(caller, node.name, invoker, oldDesc, newDesc);
        }
        return changed;
    }

    private static boolean isConstructorInvoker(MethodNode m) {
        for (java.util.List<AnnotationNode> list : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (list == null) continue;
            for (AnnotationNode a : list) {
                if (!"Lorg/spongepowered/asm/mixin/gen/Invoker;".equals(a.desc) || a.values == null) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2) if ("value".equals(a.values.get(i)) && "<init>".equals(a.values.get(i + 1))) return true;
            }
        }
        return false;
    }

    /** {@code create(name, ordinal, u, v, w, h)} becomes {@code create(name, ordinal, sprite, w, h)}: w and h kept in fresh locals, u and v popped. */
    private static void rewriteCalls(MethodNode caller, String owner, String invoker, String oldDesc, String newDesc) {
        if (caller.instructions == null) return;
        for (AbstractInsnNode in : caller.instructions.toArray()) {
            if (!(in instanceof MethodInsnNode mi) || mi.getOpcode() != INVOKESTATIC || !mi.owner.equals(owner) || !mi.name.equals(invoker) || !mi.desc.equals(oldDesc)) continue;
            int h = caller.maxLocals, w = caller.maxLocals + 1;
            caller.maxLocals += 2;
            InsnList l = new InsnList();
            l.add(new VarInsnNode(ISTORE, h));
            l.add(new VarInsnNode(ISTORE, w));
            l.add(new InsnNode(POP)); // v
            l.add(new InsnNode(POP)); // u
            l.add(new LdcInsnNode(SPRITE));
            l.add(new MethodInsnNode(INVOKESTATIC, RL, "withDefaultNamespace", "(Ljava/lang/String;)L" + RL + ";", false));
            l.add(new VarInsnNode(ILOAD, w));
            l.add(new VarInsnNode(ILOAD, h));
            caller.instructions.insertBefore(mi, l);
            mi.desc = newDesc;
            caller.maxStack = Math.max(caller.maxStack, Type.getArgumentsAndReturnSizes(oldDesc) >> 2) + 1;
        }
    }
}
