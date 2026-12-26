package legacyconnector.v1_7_10.net.minecraft.world;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityMobSpawner;
import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenDungeons;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.BlockWorld1710;
import testmod1710.Eater1710;

/** What a mod gets when it calls 1.7.10's own methods: a food's effect, the boxes in its way, a dungeon. */
class WorldBasics1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theFoodsEffectIsGivenByTheHook() throws ReflectiveOperationException {
        var world = new BlockWorld1710();
        var food = new Eater1710.Food();
        food.setPotionEffect(9, 10, 1, 1.0F);
        var eater = Eater1710.make();
        food.eaten(null, world, eater);
        assertEquals(1, eater.effects.size());
        assertEquals(9, eater.effects.get(0).getPotionID());
        assertEquals(200, eater.effects.get(0).getDuration());
        assertEquals(1, eater.effects.get(0).getAmplifier());
        food.setPotionEffect(9, 10, 1, 0.0F);
        food.eaten(null, world, eater);
        assertEquals(1, eater.effects.size(), "by chance");
        var plain = new Eater1710.PlainFood();
        plain.setPotionEffect(9, 10, 1, 1.0F);
        plain.eaten(null, world, eater);
        assertEquals(1, eater.effects.size(), "an override without super takes it away");
    }

    private static final class Solid extends Entity {
        AxisAlignedBB own, forOthers;

        Solid() {
            super((World) null);
        }

        @Override
        public void entityInit() {}

        @Override
        public AxisAlignedBB getBoundingBox() {
            return own;
        }

        @Override
        public AxisAlignedBB getCollisionBox(Entity other) {
            return forOthers;
        }
    }

    private static AxisAlignedBB box(double x) {
        return AxisAlignedBB.getBoundingBox(x, 0, 0, x + 1, 1, 1);
    }

    @Test
    void entitiesAreInTheWayToo() throws ReflectiveOperationException {
        var world = new BlockWorld1710() {
            @Override
            public net.minecraft.world.level.LevelAccessor mcc$access() {
                return null;
            }
        };
        Allocated.set(world, World.class, "mcc$level", new org.kylebeep.legacyconnector.core.worldgen.RegionRef(
                org.kylebeep.legacyconnector.EmptyBlocks.level()));
        var self = Allocated.of(Solid.class);
        var cart = Allocated.of(Solid.class);
        cart.own = box(0.5);
        world.entities = List.of(self, cart);
        assertEquals(List.of(cart.own), world.getCollidingBoundingBoxes(self, box(0)));
        self.forOthers = box(0.2);
        assertEquals(List.of(cart.own, self.forOthers), world.getCollidingBoundingBoxes(self, box(0)));
        assertEquals(List.of(cart.own), world.getCollidingBoundingBoxes(null, box(0)));
        assertEquals(List.of(), world.getCollidingBoundingBoxes(self, box(5)), "near is not enough");
        cart.own = null;
        self.forOthers = null;
        assertEquals(List.of(), world.getCollidingBoundingBoxes(self, box(0)));
    }

    @Test
    void aDungeonNeedsAnOpening() {
        var world = new BlockWorld1710();
        assertFalse(new WorldGenDungeons().generate(world, new Random(1), 0, 30, 0));
        assertTrue(world.blocks.isEmpty());
    }

    @Test
    void aDungeonIsBuilt() {
        for (int seed = 0; seed < 20; seed++) {
            var world = new BlockWorld1710();
            var first = new Random(seed);
            int rx = first.nextInt(2) + 2, rz = first.nextInt(2) + 2;
            world.blocks.put(List.of(rx + 1, 30, 0), Blocks.air);
            world.blocks.put(List.of(rx + 1, 31, 0), Blocks.air);
            var spawner = new TileEntityMobSpawner();
            world.tiles.put(List.of(0, 30, 0), spawner);
            assertTrue(new WorldGenDungeons().generate(world, new Random(seed), 0, 30, 0));
            assertSame(Blocks.mob_spawner, world.getBlock(0, 30, 0));
            assertTrue(Set.of("Skeleton", "Zombie", "Spider").contains(spawner.func_145881_a().getEntityNameToSpawn()), spawner.func_145881_a().getEntityNameToSpawn());
            var counts = new HashMap<Block, Integer>();
            for (int x = -rx; x <= rx; x++) {
                for (int z = -rz; z <= rz; z++) {
                    for (int y = 31; y <= 33; y++) assertTrue(world.isAirBlock(x, y, z), "room");
                    assertTrue(Set.of(Blocks.cobblestone, Blocks.mossy_cobblestone).contains(world.getBlock(x, 29, z)), "floor");
                    counts.merge(world.getBlock(x, 30, z), 1, Integer::sum);
                }
            }
            assertTrue(counts.getOrDefault(Blocks.chest, 0) <= 2);
            assertEquals((2 * rx + 1) * (2 * rz + 1) - 1, counts.get(Blocks.air) + counts.getOrDefault(Blocks.chest, 0));
            assertSame(Blocks.cobblestone, world.getBlock(-rx - 1, 31, 0), "walls have no moss");
            assertSame(Blocks.stone, world.getBlock(0, 34, 0), "the ceiling stays");
        }
    }

    /** 1.7.10 took a wall's block away when nothing was below it, down to the world's floor, which was y 0 there. */
    @Test
    void aDungeonBelowZeroLosesTheWallsNothingCarries() {
        for (int floor : new int[] {-64, 0}) {
            var world = new BlockWorld1710() {
                @Override
                public int mcc$buildBottom() {
                    return floor;
                }
            };
            var first = new Random(5);
            int rx = first.nextInt(2) + 2;
            world.blocks.put(List.of(rx + 1, -20, 0), Blocks.air);
            world.blocks.put(List.of(rx + 1, -19, 0), Blocks.air);
            world.blocks.put(List.of(-rx - 1, -22, 0), Blocks.air);
            world.tiles.put(List.of(0, -20, 0), new TileEntityMobSpawner());
            assertTrue(new WorldGenDungeons().generate(world, new Random(5), 0, -20, 0));
            assertEquals(floor < 0, world.isAirBlock(-rx - 1, -21, 0));
        }
    }
}
