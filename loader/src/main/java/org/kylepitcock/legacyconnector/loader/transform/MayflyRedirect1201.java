package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A 1.20.1 {@code @Redirect} of the {@code Abilities.mayfly} field read in a player method (the way mods make survival players able to toggle flight with a
 * double jump: {@code LocalPlayer.aiStep}) finds nothing in 1.21.1: NeoForge's players ask {@code mayFly()}, which reads the abilities field OR the
 * {@code CREATIVE_FLIGHT} attribute, so the field is never read there and the redirect silently did nothing (the flight toggle stayed creative-only).
 * The redirect moves onto the {@code mayFly()} call. Its handler gets an adapter taking the player instead of the abilities: it answers the mod's own result
 * (computed from the player's abilities) OR what {@code mayFly()} answered, so the attribute keeps working beside the mod's change.
 */
final class MayflyRedirect1201 implements Opcodes {
    private static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
    private static final String ABILITIES = "net/minecraft/world/entity/player/Abilities";
    private static final String PLAYER = "net/minecraft/world/entity/player/Player";
    private static final List<String> PLAYERS = List.of(PLAYER, "net/minecraft/client/player/LocalPlayer", "net/minecraft/client/player/AbstractClientPlayer",
            "net/minecraft/client/player/RemotePlayer", "net/minecraft/server/level/ServerPlayer");

    private MayflyRedirect1201() {}

    static int apply(ClassNode node, List<String> targets) {
        if (targets.size() != 1 || !PLAYERS.contains(targets.get(0))) return 0;
        int changed = 0;
        for (MethodNode old : List.copyOf(node.methods)) {
            if ((old.access & ACC_STATIC) != 0 || !old.desc.startsWith("(L" + ABILITIES + ";)Z")) continue;
            if (wrap(node, old, old.visibleAnnotations, targets.get(0)) || wrap(node, old, old.invisibleAnnotations, targets.get(0))) changed++;
        }
        return changed;
    }

    private static boolean wrap(ClassNode node, MethodNode old, List<AnnotationNode> annotations, String owner) {
        if (annotations == null) return false;
        for (AnnotationNode redirect : annotations) {
            if (!REDIRECT.equals(redirect.desc) || !(value(redirect, "at") instanceof AnnotationNode point)) continue;
            if (!"FIELD".equals(value(point, "value")) || !(value(point, "target") instanceof String target)) continue;
            if (!target.startsWith("L" + ABILITIES + ";") || !(target.contains(";mayfly:Z") || target.contains(";f_35936_:Z"))) continue;
            String name = "legacyconnector$mayFly$" + old.name;
            String desc = "(L" + owner + ";)Z";
            if (node.methods.stream().anyMatch(m -> m.name.equals(name) && m.desc.equals(desc))) continue;
            // the call moves from the field read to mayFly(); a FIELD point's opcode no longer applies
            List<Object> values = new ArrayList<>();
            for (int i = 0; i < point.values.size(); i += 2) {
                String key = (String) point.values.get(i);
                if ("opcode".equals(key)) continue;
                values.add(key);
                values.add("value".equals(key) ? "INVOKE" : "target".equals(key) ? "L" + owner + ";mayFly()Z" : point.values.get(i + 1));
            }
            point.values = values;
            annotations.remove(redirect);
            MethodNode adapter = new MethodNode(ACC_PRIVATE | ACC_SYNTHETIC, name, desc, null, null);
            if (annotations == old.visibleAnnotations) adapter.visibleAnnotations = new ArrayList<>(List.of(redirect));
            else adapter.invisibleAnnotations = new ArrayList<>(List.of(redirect));
            adapter.instructions.add(new VarInsnNode(ALOAD, 0));
            adapter.instructions.add(new VarInsnNode(ALOAD, 1));
            adapter.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, PLAYER, "getAbilities", "()L" + ABILITIES + ";", false));
            adapter.instructions.add(new MethodInsnNode((old.access & ACC_PRIVATE) != 0 ? INVOKESPECIAL : INVOKEVIRTUAL, node.name, old.name, old.desc, false));
            adapter.instructions.add(new VarInsnNode(ALOAD, 1));
            adapter.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, owner, "mayFly", "()Z", false));
            adapter.instructions.add(new InsnNode(IOR));
            adapter.instructions.add(new InsnNode(IRETURN));
            adapter.maxLocals = 2;
            adapter.maxStack = 3;
            node.methods.add(adapter);
            return true;
        }
        return false;
    }

    private static Object value(AnnotationNode annotation, String key) {
        if (annotation.values != null) for (int i = 0; i < annotation.values.size(); i += 2) {
            if (key.equals(annotation.values.get(i))) return annotation.values.get(i + 1);
        }
        return null;
    }
}
