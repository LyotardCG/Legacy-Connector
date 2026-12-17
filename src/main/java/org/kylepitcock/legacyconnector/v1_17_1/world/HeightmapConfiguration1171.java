package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.world.level.levelgen.Heightmap;

/** 1.17's {@code HeightmapConfiguration}: the heightmap a decorator puts a position on. */
public class HeightmapConfiguration1171 implements DecoratorConfiguration1171 {
    public final Heightmap.Types heightmap;

    public HeightmapConfiguration1171(Heightmap.Types heightmap) {
        this.heightmap = heightmap;
    }
}
