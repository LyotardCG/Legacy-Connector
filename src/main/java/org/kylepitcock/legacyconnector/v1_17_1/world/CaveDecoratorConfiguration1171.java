package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.world.level.levelgen.placement.CaveSurface;

/** 1.17's {@code CaveDecoratorConfiguration}: the floor or ceiling of a cave, searched up to {@code floorToCeilingSearchRange} blocks. */
public class CaveDecoratorConfiguration1171 implements DecoratorConfiguration1171 {
    public final CaveSurface surface;
    public final int floorToCeilingSearchRange;

    public CaveDecoratorConfiguration1171(CaveSurface surface, int floorToCeilingSearchRange) {
        this.surface = surface;
        this.floorToCeilingSearchRange = floorToCeilingSearchRange;
    }
}
