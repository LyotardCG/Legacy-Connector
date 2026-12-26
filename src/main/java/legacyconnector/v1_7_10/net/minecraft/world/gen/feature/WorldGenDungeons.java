package legacyconnector.v1_7_10.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityChest;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityMobSpawner;
import legacyconnector.v1_7_10.net.minecraft.util.WeightedRandomChestContent;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraftforge.common.ChestGenHooks;
import legacyconnector.v1_7_10.net.minecraftforge.common.DungeonHooks;

/** 1.7.10's dungeon room, for generators that place one themselves (the modern overworld has its own monster rooms). */
public class WorldGenDungeons extends WorldGenerator {
    private static boolean solid(World world, int x, int y, int z) {
        return world.getBlock(x, y, z).getMaterial().isSolid();
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        int height = 3;
        int rx = random.nextInt(2) + 2, rz = random.nextInt(2) + 2;
        int openings = 0;
        for (int px = x - rx - 1; px <= x + rx + 1; ++px) {
            for (int py = y - 1; py <= y + height + 1; ++py) {
                for (int pz = z - rz - 1; pz <= z + rz + 1; ++pz) {
                    if ((py == y - 1 || py == y + height + 1) && !solid(world, px, py, pz)) return false;
                    boolean wall = px == x - rx - 1 || px == x + rx + 1 || pz == z - rz - 1 || pz == z + rz + 1;
                    if (wall && py == y && world.isAirBlock(px, py, pz) && world.isAirBlock(px, py + 1, pz)) ++openings;
                }
            }
        }
        if (openings < 1 || openings > 5) return false;

        for (int px = x - rx - 1; px <= x + rx + 1; ++px) {
            for (int py = y + height; py >= y - 1; --py) {
                for (int pz = z - rz - 1; pz <= z + rz + 1; ++pz) {
                    boolean inside = px != x - rx - 1 && py != y - 1 && pz != z - rz - 1 && px != x + rx + 1 && py != y + height + 1 && pz != z + rz + 1;
                    // 1.7.10 asked for y 0, its lowest
                    if (inside || py >= world.mcc$buildBottom() && !solid(world, px, py - 1, pz)) world.setBlockToAir(px, py, pz);
                    else if (solid(world, px, py, pz)) {
                        world.setBlock(px, py, pz, py == y - 1 && random.nextInt(4) != 0 ? Blocks.mossy_cobblestone : Blocks.cobblestone, 0, 2);
                    }
                }
            }
        }

        for (int chest = 0; chest < 2; ++chest) {
            for (int attempt = 0; attempt < 3; ++attempt) {
                int px = x + random.nextInt(rx * 2 + 1) - rx, pz = z + random.nextInt(rz * 2 + 1) - rz;
                if (!world.isAirBlock(px, y, pz)) continue;
                int walls = 0;
                if (solid(world, px - 1, y, pz)) ++walls;
                if (solid(world, px + 1, y, pz)) ++walls;
                if (solid(world, px, y, pz - 1)) ++walls;
                if (solid(world, px, y, pz + 1)) ++walls;
                if (walls != 1) continue;
                world.setBlock(px, y, pz, Blocks.chest, 0, 2);
                if (world.getTileEntity(px, y, pz) instanceof TileEntityChest tile) {
                    WeightedRandomChestContent.generateChestContents(random, ChestGenHooks.getItems(ChestGenHooks.DUNGEON_CHEST, random), tile,
                            ChestGenHooks.getCount(ChestGenHooks.DUNGEON_CHEST, random));
                }
                break;
            }
        }

        world.setBlock(x, y, z, Blocks.mob_spawner, 0, 2);
        if (world.getTileEntity(x, y, z) instanceof TileEntityMobSpawner spawner) spawner.func_145881_a().setEntityName(pickMobSpawner(random));
        else System.err.println("Failed to fetch mob spawner entity at (" + x + ", " + y + ", " + z + ")");
        return true;
    }

    private String pickMobSpawner(Random random) {
        return DungeonHooks.getRandomDungeonMob(random);
    }
}
