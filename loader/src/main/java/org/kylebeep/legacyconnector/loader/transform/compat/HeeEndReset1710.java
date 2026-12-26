package org.kylebeep.legacyconnector.loader.transform.compat;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * MOD-SPECIFIC FIX (Hardcore Ender Expansion, 1.7.10), kept isolated so it is easy to remove. Its temple ritual resets the End: it sends the
 * players out, has the dimension unloaded, waits for the unload event and deletes {@code DIM1}. The layer's {@code DimensionManager} does that
 * as Forge did, except for three things only this mod's code can tell:
 * <ul>
 *   <li>its request may not wait for chunk loading tickets in the End (Forge did not look at them), or the ritual hangs;</li>
 *   <li>with {@code legacy.unloadGameDimensions} off the ritual must not start: the item says it is disabled, as with the mod's own switch,
 *       and an egg placed in a temple stays a block;</li>
 *   <li>a reset that a former build of the layer started and could never finish is not finished unasked years later.</li>
 * </ul>
 * Every change replaces or adds a call that leaves the operand stack as it was.
 */
public final class HeeEndReset1710 {
    private static final String HOOKS = "org/kylebeep/legacyconnector/compat/mods/hee/EndResetHooks";
    private static final String EVENTS = "chylex/hee/mechanics/misc/TempleEvents";

    private HeeEndReset1710() {}

    public static int apply(ClassNode node, LegacyVersion version) {
        if (version != LegacyVersion.V1_7_10 || !node.name.startsWith("chylex/hee/")) return 0;
        int changed = 0;
        for (MethodNode m : node.methods) {
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                switch (node.name) {
                    case EVENTS -> {
                        if (insn instanceof MethodInsnNode c && c.name.equals("unloadWorld") && c.desc.equals("(I)V")
                                && c.owner.endsWith("net/minecraftforge/common/DimensionManager")) {
                            m.instructions.set(c, hook("unloadWorld", "(I)V"));
                            changed++;
                        }
                    }
                    case "chylex/hee/entity/block/EntityBlockTempleDragonEgg" -> {
                        if (insn instanceof MethodInsnNode c && c.owner.equals(EVENTS) && c.name.equals("destroyWorld")) {
                            m.instructions.insertBefore(c, hook("started", "()V"));
                            changed++;
                        }
                    }
                    case "chylex/hee/system/savedata/types/DragonSavefile" -> {
                        if (m.name.equals("onLoad") && insn instanceof FieldInsnNode f && f.getOpcode() == Opcodes.PUTFIELD && f.name.equals("shouldDestroyEnd")
                                && f.getPrevious().getOpcode() == Opcodes.DUP_X1) {
                            m.instructions.insert(f, hook("resume", "(Z)Z"));
                            changed++;
                        }
                    }
                    case "chylex/hee/block/BlockDragonEggCustom" -> {
                        if (insn instanceof MethodInsnNode c && c.owner.equals("java/util/Set") && c.name.equals("isEmpty")) {
                            m.instructions.set(c, hook("noRitual", "(Ljava/util/Set;)Z"));
                            changed++;
                        }
                    }
                    case "chylex/hee/item/ItemTempleCaller" -> {
                        if (insn instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETSTATIC && f.owner.equals(node.name) && f.name.equals("isEnabled")) {
                            m.instructions.insert(f, hook("callerEnabled", "(Z)Z"));
                            changed++;
                        }
                    }
                    default -> {
                    }
                }
            }
        }
        return changed;
    }

    private static MethodInsnNode hook(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, name, desc, false);
    }
}
