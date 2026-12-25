package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;

/**
 * Coremod hook sites (generic, {@code CoremodSites.NEIGHBOR_POWERED}, {@code POWER_LEVEL}; 1.12.2 {@code REDSTONE_POWER}, {@code STRONG_POWER}): coremods
 * changed what {@code World.isBlockIndirectlyGettingPowered}, {@code getIndirectPowerLevelTo}, {@code getRedstonePower} and {@code getStrongPower} answer.
 * Mixin 0.8.5 (Forge 1.20.1) cannot inject into {@code SignalGetter}'s default methods, so the level overrides them with the same body (1.20.1's) plus
 * the hooks. Only real levels; a no-op without such hooks.
 */
@CoremodHook
@Mixin(Level.class)
public abstract class SignalGetterHookMixin {
    @Shadow
    public abstract BlockState getBlockState(BlockPos pos);

    private Level legacyconnector$coremodSignalLevel() {
        return (Level) (Object) this;
    }

    public int getDirectSignal(BlockPos pos, Direction side) {
        Level level = legacyconnector$coremodSignalLevel();
        if (CoremodSites1122.STRONG_POWER.listed()) {
            int power = CoremodSites1122.power(CoremodSites1122.STRONG_POWER, level, pos, side);
            if (power != 0) return power;
        }
        return getBlockState(pos).getDirectSignal(level, pos, side);
    }

    public int getSignal(BlockPos pos, Direction side) {
        Level level = legacyconnector$coremodSignalLevel();
        if (CoremodSites1122.REDSTONE_POWER.listed()) {
            int power = CoremodSites1122.power(CoremodSites1122.REDSTONE_POWER, level, pos, side);
            if (power != 0) return power;
        }
        BlockState state = getBlockState(pos);
        int i = state.getSignal(level, pos, side);
        int power = state.shouldCheckWeakPower(level, pos, side) ? Math.max(i, level.getDirectSignalTo(pos)) : i;
        return CoremodSites.POWER_LEVEL.listed() ? CoremodSites.powerLevel(level, pos, side, power) : power;
    }

    public boolean hasNeighborSignal(BlockPos pos) {
        Level level = legacyconnector$coremodSignalLevel();
        boolean powered = getSignal(pos.below(), Direction.DOWN) > 0 || getSignal(pos.above(), Direction.UP) > 0
                || getSignal(pos.north(), Direction.NORTH) > 0 || getSignal(pos.south(), Direction.SOUTH) > 0
                || getSignal(pos.west(), Direction.WEST) > 0 || getSignal(pos.east(), Direction.EAST) > 0;
        return CoremodSites.NEIGHBOR_POWERED.listed() ? CoremodSites.neighborPowered(level, pos, powered) : powered;
    }
}
