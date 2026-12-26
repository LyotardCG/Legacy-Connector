package org.kylebeep.legacyconnector.v1_14_4.world;

import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.Area;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.BigContext;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits.AreaTransformer1;

/**
 * 1.14's {@code VoronoiZoom}: the last layer of a biome stack, four blocks per pixel with uneven borders (1.15 moved that into the biome zoomers, where
 * the numbers are the world's and not the stack's).
 */
public enum VoronoiZoom1144 implements AreaTransformer1 {
    INSTANCE;

    @Override
    public int applyPixel(BigContext<?> context, Area area, int x, int z) {
        int i = x - 2, j = z - 2;
        int x0 = i >> 2 << 2, z0 = j >> 2 << 2;
        int dx = i & 3, dz = j & 3;
        double[] distance = new double[4];
        for (int corner = 0; corner < 4; corner++) {
            int right = (corner & 1) * 4, down = (corner >> 1) * 4;
            context.initRandom(x0 + right, z0 + down);
            double cx = (context.nextRandom(1024) / 1024.0 - 0.5) * 3.6 + right;
            double cz = (context.nextRandom(1024) / 1024.0 - 0.5) * 3.6 + down;
            distance[corner] = (dz - cz) * (dz - cz) + (dx - cx) * (dx - cx);
        }
        int nearest = 3;
        for (int corner = 0; corner < 3; corner++) {
            boolean less = true;
            for (int other = 0; other < 4; other++) less &= other == corner || distance[corner] < distance[other];
            if (less) {
                nearest = corner;
                break;
            }
        }
        // 1.14 cut the two right corners to a byte; mods' biomes have numbers above 255, which that turned into other biomes, so the cut is left out
        return area.get(getParentX(x0 + (nearest & 1) * 4), getParentY(z0 + (nearest >> 1) * 4));
    }

    @Override
    public int getParentX(int x) {
        return x >> 2;
    }

    @Override
    public int getParentY(int z) {
        return z >> 2;
    }
}
