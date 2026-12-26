package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Forge 31 (1.15.2) to 47 (1.20.1) patched the game's {@code Teleporter} / {@code PortalForcer} to implement {@code ITeleporter}, so a mod's subclass overrides
 * {@code placeEntity} or {@code getPortalInfo} without naming the interface. The 1.21.1 class does not implement it: the travel then took the subclass for no
 * teleporter and never asked it. A direct subclass names the interface itself here, and a super call of one of its methods goes to the interface's default.
 */
final class ForcerTeleporter1201Pass {
    static final String FORCER = "net/minecraft/world/level/portal/PortalForcer";
    static final String TELEPORTER = "legacyconnector/v1_20_1/net/minecraftforge/common/util/ITeleporter";

    private ForcerTeleporter1201Pass() {}

    static int apply(ClassNode node) {
        if (!FORCER.equals(node.superName) || mixin(node)) return 0;
        int n = 0;
        if (!node.interfaces.contains(TELEPORTER)) {
            node.interfaces.add(TELEPORTER);
            n++;
        }
        for (MethodNode m : node.methods) {
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL && call.owner.equals(FORCER) && declares(call)) {
                    call.owner = TELEPORTER;
                    call.itf = true;
                    n++;
                }
            }
        }
        return n;
    }

    /** The interface's default methods; Forge 25's {@code placeEntity(world, entity, yaw)} is none of them. */
    private static boolean declares(MethodInsnNode call) {
        return switch (call.name) {
            case "placeEntity" -> call.desc.endsWith(")Lnet/minecraft/world/entity/Entity;");
            case "getPortalInfo", "playTeleportSound", "isVanilla" -> true;
            default -> false;
        };
    }

    /** An interface of a mixin class would be merged into its target. */
    private static boolean mixin(ClassNode node) {
        return node.invisibleAnnotations != null && node.invisibleAnnotations.stream().anyMatch(a -> a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;"));
    }
}
