package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.world.Teleporter;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.WorldServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.PortalsForTests;
import testmod1710.Portals1710;

/** The game's own teleporter of 1.7.10: at the nearest nether portal, else at a new one; the exit and the turning read from its bytecode. */
class Portals1710Test {
    @BeforeAll
    static void game() {
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static Portals1710.Walker arrived(BlocksLevel level, int direction) throws ReflectiveOperationException {
        var mob = HostedMob1710.in(Portals1710.Walker.class, level).facing(direction);
        mob.setLocationAndAngles(0.5, 64.0, 0.5, 30.0F, 0.0F);
        Entity.mcc$set$motionX(mob, 0.25);
        Entity.mcc$set$motionZ(mob, 0.5);
        return mob;
    }

    private static WorldServer world(BlocksLevel level) {
        return assertInstanceOf(WorldServer.class, World.mcc$wrap(level));
    }

    private static void at(Entity mob, double x, double y, double z, float yaw, double motionX, double motionZ) {
        assertArrayEquals(new double[] {x, y, z}, new double[] {Entity.mcc$get$posX(mob), Entity.mcc$get$posY(mob), Entity.mcc$get$posZ(mob)}, 1.0E-6);
        assertEquals(0.0F, net.minecraft.util.Mth.degreesDifference(yaw, Entity.mcc$get$rotationYaw(mob)), 1.0E-3F);
        assertEquals(motionX, Entity.mcc$get$motionX(mob), 1.0E-6);
        assertEquals(motionZ, Entity.mcc$get$motionZ(mob), 1.0E-6);
    }

    @Test
    void itComesOutOfTheNearestPortal() throws ReflectiveOperationException {
        var level = PortalsForTests.nether();
        PortalsForTests.portal(level, new BlockPos(100, 64, 5), Direction.Axis.X);
        PortalsForTests.portal(level, new BlockPos(10, 64, 5), Direction.Axis.X);
        var teleporter = new Teleporter(world(level));
        var straight = arrived(level, 0);
        teleporter.placeInPortal(straight, 0, 0, 0, 30.0F);
        at(straight, 11.0, 64.5, 6.0, 30.0F, 0.25, 0.5);
        var turned = arrived(level, 2);
        teleporter.placeInPortal(turned, 0, 0, 0, 30.0F);
        at(turned, 11.0, 64.5, 6.0, -150.0F, -0.25, -0.5);
        assertEquals(1, PortalsForTests.places(level).searches, "the second one from there goes where the first went");
        assertEquals(1, teleporter.destinationCoordinateKeys.size());
        assertEquals(0, PortalsForTests.builder(level).built);
    }

    @Test
    void aWallInFrontSendsItOutAtTheBack() throws ReflectiveOperationException {
        var level = PortalsForTests.nether();
        PortalsForTests.portal(level, new BlockPos(10, 64, 5), Direction.Axis.X);
        level.put(new BlockPos(10, 64, 6), Blocks.STONE.defaultBlockState());
        level.put(new BlockPos(11, 65, 6), Blocks.STONE.defaultBlockState());
        var mob = arrived(level, 0);
        assertTrue(new Teleporter(world(level)).placeInExistingPortal(mob, 0, 0, 0, 30.0F));
        at(mob, 11.0, 64.5, 5.0, 210.0F, -0.25, -0.5);
    }

    @Test
    void whereThereIsNoneOneIsBuilt() throws ReflectiveOperationException {
        var level = PortalsForTests.nether();
        PortalsForTests.portal(level, new BlockPos(140, 64, 5), Direction.Axis.X);
        var mob = arrived(level, 0);
        var teleporter = new Teleporter(world(level));
        assertFalse(teleporter.placeInExistingPortal(mob, 0, 0, 0, 30.0F), "further than 128 blocks");
        teleporter.placeInPortal(mob, 0, 0, 0, 30.0F);
        assertEquals(1, PortalsForTests.builder(level).built);
        assertEquals(70.5, Entity.mcc$get$posY(mob), 1.0E-6);
        assertTrue(Math.abs(Entity.mcc$get$posX(mob) - 4.0) <= 1.0 && Math.abs(Entity.mcc$get$posZ(mob) - 4.0) <= 1.0);
    }

    @Test
    void withoutRoomForOneItStays() throws ReflectiveOperationException {
        var level = PortalsForTests.nether();
        PortalsForTests.builder(level).next = null;
        var mob = arrived(level, 0);
        new Teleporter(world(level)).placeInPortal(mob, 0, 0, 0, 30.0F);
        at(mob, 0.5, 64.0, 0.5, 30.0F, 0.25, 0.5);
    }

    @Test
    void aTeleporterWithTheOldestHooksPlacesByThemAlone() throws ReflectiveOperationException {
        var level = PortalsForTests.nether();
        var old = new Portals1710.Old(world(level));
        var mob = arrived(level, 0);
        old.placeInPortal(mob, 0, 0, 0, 30.0F);
        assertEquals(1, old.asked);
        assertEquals(0, PortalsForTests.builder(level).built);
        at(mob, 0.5, 64.0, 0.5, 30.0F, 0.25, 0.5);
    }

    @Test
    void aPortalBlockOfAModStartsTheJourney() throws ReflectiveOperationException {
        var mob = arrived(PortalsForTests.nether(), 0);
        var host = HostedMob1710.host(mob);
        assertNull(host.portalProcess);
        mob.setInPortal();
        assertNotNull(host.portalProcess);
        assertTrue(host.portalProcess.isInsidePortalThisTick());
        host.portalProcess = null;
        host.setPortalCooldown(5);
        mob.setInPortal();
        assertNull(host.portalProcess, "not again so soon");
        assertTrue(host.getPortalCooldown() > 5);
    }
}
