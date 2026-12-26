package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Up to 1.19.2 {@code Level} declared the questions about redstone signals itself, and mods hook them there (signals of blocks that are no source, a torch
 * with a weaker signal). 1.21.1 has them as default methods of {@code SignalGetter}, which {@code Level} only inherits, and Mixin injects only into methods
 * a class declares. Declared again here ({@code E} rows of {@code forward/1.20.1/mixin-targets.tsv}); the game asks a level through them.
 * <p>{@code getSignal} calls the inherited method, so other hooks of that one keep running: a mod's hook at its head or returns applies, one at a call
 * inside it does not. The other two have the 1.19.2 body (its bytecode; 1.21.1's is the same) when a translated mixin hooks them, else the inherited one.
 */
@Mixin(value = Level.class, priority = 100)
public abstract class LevelSignalsLegacy1192Mixin implements LevelAccessor {
    /** 0 not asked yet, 1 no translated mixin hooks it, 2 one does ({@link LegacyHookTargets}). */
    @Unique
    private static byte lc$directHooked;
    @Unique
    private static byte lc$bestHooked;

    @Unique
    private static byte lc$asked(String name) {
        return LegacyHookTargets.hooked("net/minecraft/world/level/Level", name, "(Lnet/minecraft/core/BlockPos;)I") ? (byte) 2 : (byte) 1;
    }

    @Override
    public int getSignal(BlockPos pos, Direction side) {
        return LevelAccessor.super.getSignal(pos, side);
    }

    @Override
    public int getDirectSignalTo(BlockPos pos) {
        if (lc$directHooked == 0) lc$directHooked = lc$asked("getDirectSignalTo");
        if (lc$directHooked == 1) return LevelAccessor.super.getDirectSignalTo(pos);
        int power = 0;
        power = Math.max(power, this.getDirectSignal(pos.below(), Direction.DOWN));
        if (power >= 15) return power;
        power = Math.max(power, this.getDirectSignal(pos.above(), Direction.UP));
        if (power >= 15) return power;
        power = Math.max(power, this.getDirectSignal(pos.north(), Direction.NORTH));
        if (power >= 15) return power;
        power = Math.max(power, this.getDirectSignal(pos.south(), Direction.SOUTH));
        if (power >= 15) return power;
        power = Math.max(power, this.getDirectSignal(pos.west(), Direction.WEST));
        if (power >= 15) return power;
        power = Math.max(power, this.getDirectSignal(pos.east(), Direction.EAST));
        return power;
    }

    @Override
    public int getBestNeighborSignal(BlockPos pos) {
        if (lc$bestHooked == 0) lc$bestHooked = lc$asked("getBestNeighborSignal");
        if (lc$bestHooked == 1) return LevelAccessor.super.getBestNeighborSignal(pos);
        int best = 0;
        for (Direction side : DIRECTIONS) {
            int power = this.getSignal(pos.relative(side), side);
            if (power >= 15) return 15;
            if (power > best) best = power;
        }
        return best;
    }
}
