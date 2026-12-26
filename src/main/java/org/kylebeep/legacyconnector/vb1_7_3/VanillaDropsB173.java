package org.kylebeep.legacyconnector.vb1_7_3;

import java.util.Random;

/**
 * What Beta 1.7.3's own blocks answered for {@code idDropped}, {@code quantityDropped} and {@code damageDropped}, by block id. A mod's tool or machine
 * that mines for itself asks these three and makes the stack (an area pickaxe, a miner): the shim's vanilla blocks have no classes of their own, so they
 * answered "the block itself" and stone gave stone, coal ore coal ore. Blocks not named here did drop themselves.
 */
public final class VanillaDropsB173 {
    private VanillaDropsB173() {}

    /** The item id, 0 or -1 for nothing, as each block had it. */
    public static int id(int block, int meta, Random random) {
        return switch (block) {
            case 1, 67 -> 4; // stone, cobblestone stairs: cobblestone
            case 2, 60 -> 3; // grass, farmland: dirt
            case 13 -> random.nextInt(10) == 0 ? 318 : 13; // gravel: flint
            case 16 -> 263;
            case 18 -> 6;
            case 21 -> 351;
            case 26 -> (meta & 8) != 0 ? 0 : 355; // the foot of a bed
            case 30 -> 287; // cobweb: string
            case 31 -> random.nextInt(8) == 0 ? 295 : -1; // tall grass: seeds
            case 32 -> -1;
            case 43 -> 44;
            case 53 -> 5; // wooden stairs: planks
            case 55, 73, 74 -> 331;
            case 56 -> 264;
            case 59 -> meta == 7 ? 296 : -1; // wheat
            case 62 -> 61;
            case 63, 68 -> 323;
            case 64 -> (meta & 8) != 0 ? 0 : 324; // the lower half of a door
            case 71 -> (meta & 8) != 0 ? 0 : 330;
            case 75 -> 76;
            case 78, 80 -> 332;
            case 82 -> 337;
            case 83 -> 338;
            case 89 -> 348;
            case 93, 94 -> 356;
            default -> block;
        };
    }

    public static int count(int block, Random random) {
        return switch (block) {
            // fluids, glass, piston parts, TNT, bookshelf, fire, spawner, snow layer, ice, portal, cake, locked chest
            case 8, 9, 10, 11, 20, 34, 36, 46, 47, 51, 52, 78, 79, 90, 92, 95 -> 0;
            case 18 -> random.nextInt(20) == 0 ? 1 : 0;
            case 21 -> 4 + random.nextInt(5);
            case 43 -> 2;
            case 73, 74 -> 4 + random.nextInt(2);
            case 80, 82 -> 4;
            case 89 -> 2 + random.nextInt(3);
            default -> 1;
        };
    }

    public static int meta(int block, int meta) {
        return switch (block) {
            case 6, 18 -> meta & 3;
            case 17, 35, 43, 44 -> meta;
            case 21 -> 4; // lapis lazuli
            default -> 0;
        };
    }
}
