package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.block.entity.BlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.entity.Entity;
import legacyconnector.vb1_7_3.net.minecraft.world.World;
import legacyconnector.vb1_7_3.net.minecraft.world.dimension.Dimension;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** World objects a mod makes itself (no native level behind them), and the parts of Beta's world tick that work on them. */
class WorldObjectB173Test {
    @BeforeAll static void boot() throws Exception { InteractionManagerB173Test.bootstrap(); }

    private static World world() { return new World(null, "Own", new Dimension(), 42L); }

    private static class Walker extends Entity {
        int ticks;
        double step;
        Walker(World world) { super(world); }
        @Override public void tick() { ticks++; x += step; }
    }

    @Test void ownWorldHasItsNameSeedClockAndDimension() {
        var dimension = new Dimension();
        var world = new World(null, "Own", dimension, 42L);
        assertNull(world.storage);
        assertNull(world.mcc$level());
        assertSame(dimension, world.dimension);
        assertSame(world, dimension.world);
        assertEquals("Own", world.getProperties().getName());
        assertEquals(42L, world.getSeed());
        assertEquals(0L, world.getTime());
        world.tick();
        world.tick();
        assertEquals(2L, world.getTime());
        assertEquals(0, world.getBlockId(1, 2, 3));
        assertNull(world.getBlockEntity(1, 2, 3));
        assertTrue(world.isAir(1, 2, 3));
    }

    @Test void anotherDimensionWithoutALevelStartsWithTheOldWorldsProperties() {
        var from = world();
        from.setTime(1234L);
        from.properties.setSpawn(5, 70, -9);
        from.properties.setRaining(true);
        var dimension = new Dimension();
        dimension.id = 77;
        var to = new World(from, dimension);
        assertSame(to, dimension.world);
        assertEquals(1234L, to.getTime());
        assertEquals(42L, to.getSeed());
        assertEquals(70, to.getSpawnPos().y);
        assertTrue(to.getProperties().getRaining());
        to.setTime(1L);
        assertEquals(1234L, from.getTime(), "a copy, not the same clock");
    }

    @Test void updateWithoutTickOnlyRemembersThePlace() {
        var world = world();
        var walker = new Walker(world);
        walker.x = 33; walker.y = 70; walker.z = -1; walker.yaw = 12; walker.pitch = 3;
        world.updateEntity(walker, false);
        assertEquals(0, walker.ticks);
        assertEquals(33, walker.lastTickX);
        assertEquals(12, walker.prevYaw);
        assertEquals(2, walker.chunkX);
        assertEquals(4, walker.chunkSlice);
        assertEquals(-1, walker.chunkZ);
    }

    @Test void updateTicksRepairsAndGoesOnToTheRider() {
        var world = world();
        var mount = new Walker(world);
        mount.x = 4; mount.step = Double.NaN; mount.yaw = 7;
        var rider = new Walker(world);
        mount.passenger = rider;
        rider.vehicle = mount;
        world.updateEntity(mount);
        assertEquals(1, mount.ticks);
        assertEquals(4, mount.x, "a position that is no number goes back");
        assertEquals(1, rider.ticks);
        rider.dead = true;
        world.updateEntity(mount);
        assertNull(mount.passenger);
        assertNull(rider.vehicle);
        assertEquals(1, rider.ticks);
    }

    @Test void entityListsLoseTheDeadAndTheUnloaded() {
        var world = world();
        var stays = new Walker(world); var dead = new Walker(world); var unloaded = new Walker(world);
        dead.dead = true;
        stays.vehicle = dead;
        world.entities.addAll(List.of(stays, dead, unloaded));
        world.updateEntityLists();
        assertEquals(List.of(stays, unloaded), world.entities);
        assertNull(stays.vehicle);
        // a mod names one entity 400 times to be sure it goes
        world.unloadEntities(java.util.Collections.nCopies(400, unloaded));
        assertEquals(List.of(stays), world.entities);
        assertFalse(unloaded.dead, "unloading is not dying");
        world.tickEntities();
        assertEquals(1, stays.ticks);
    }

    @Test void blockActionReachesTheBlock() {
        var actions = new ArrayList<String>();
        int id = 251;
        Block before = Block.BLOCKS[id];
        Block.BLOCKS[id] = null;
        try {
            new Block(id, 0, Material.STONE) {
                @Override public void onBlockAction(World world, int x, int y, int z, int a, int b) { actions.add(x + " " + y + " " + z + " " + a + " " + b); }
            };
            var world = new World(null, "Own", new Dimension(), 0L) {
                @Override public int getBlockId(int x, int y, int z) { return y == 5 ? id : 0; }
            };
            world.playNoteBlockActionAt(1, 5, 3, 2, 24);
            world.playNoteBlockActionAt(1, 6, 3, 2, 24);
            assertEquals(List.of("1 5 3 2 24"), actions);
        } finally {
            Block.BLOCKS[id] = before;
        }
    }

    @Test void callsWithoutALevelAreHarmless() {
        var world = world();
        world.updateBlockEntity(0, 0, 0, new BlockEntity() {});
        world.disconnect();
        var player = new legacyconnector.vb1_7_3.net.minecraft.entity.player.ClientPlayerEntity(world) {};
        world.addPlayer(player);
        world.addPlayer(player);
        assertEquals(List.of(player), world.players);
        assertEquals(List.of(player), world.entities);
    }
}
