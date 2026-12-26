package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime;

/**
 * Forge 25 to 31 (1.13.2 to 1.15.2) made ladders, vines and scaffolding climbable by their class ({@code LadderBlock.isLadder} and so on answered true), so a
 * mod's own ladder was one without saying so. Since 1.16 only the tag {@code minecraft:climbable} counts, which those mods do not have.
 */
public final class OldLadders1152 {
    /** A mod's patch of {@code Entity.move} has every climbable block count as the ladder for the steps heard while climbing. */
    public static volatile boolean everyLadderSteps;

    private OldLadders1152() {}

    /** Whether a ladder, vine or scaffolding block is one of a mod of 1.15.2 or older. Asked for blocks of these classes only ({@code OldLadderBlocks1152Mixin}). */
    public static boolean climbable(Block block) {
        return Forge1201Runtime.before1165(Forge1201Runtime.sourceVersion(BuiltInRegistries.BLOCK.getKey(block).getNamespace()));
    }

    /**
     * Whether climbing the block under the entity makes its steps heard. Up to 1.15.2 only the vanilla ladder did ({@code Entity.move} compared the block with
     * it), a mod's ladder was silent unless a mod patched that.
     */
    public static boolean steps(BlockState state, Entity entity) {
        return everyLadderSteps && state.isLadder(entity.level(), entity.getOnPos(), entity instanceof LivingEntity living ? living : null);
    }
}
