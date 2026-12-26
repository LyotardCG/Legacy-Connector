package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.ImmutableList;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;
import testmod1122.SuperCaller;

/** Hooks the host asks of a mod's entity, each with an override that calls {@code super}: asked once, answered by the game, never the host again. Velocity, middle click and controlling rider: examplemod.HostSuperCalls1122Test. */
class HookSuperCalls1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void theCollision() throws ReflectiveOperationException {
        var left = at(0);
        var right = at(0.5);
        left.mcc$entity.push(right.mcc$entity);
        assertEquals(Map.of("applyEntityCollision", 1), left.asked);
        assertTrue(left.mcc$entity.getDeltaMovement().x < 0, "pushed away: " + left.mcc$entity.getDeltaMovement());
        assertTrue(right.mcc$entity.getDeltaMovement().x > 0, "pushed away: " + right.mcc$entity.getDeltaMovement());
    }

    @Test
    void theRiderIsPlaced() throws ReflectiveOperationException {
        var mount = at(0);
        var rider = at(5);
        set(net.minecraft.world.entity.Entity.class, "passengers", mount.mcc$entity, ImmutableList.of(rider.mcc$entity));
        ((Host) mount.mcc$entity).place(rider.mcc$entity);
        assertEquals(Map.of("updateRiderPosition", 1), mount.asked);
        assertEquals(0, rider.mcc$entity.getX(), 1.0E-6);
        assertTrue(rider.mcc$entity.getY() > 64, "above the mount: " + rider.mcc$entity.getY());
    }

    @Test
    void thePiston() throws ReflectiveOperationException {
        var legacy = at(0);
        assertEquals(net.minecraft.world.level.material.PushReaction.NORMAL, legacy.mcc$entity.getPistonPushReaction());
        assertEquals(Map.of("getPushReaction", 1), legacy.asked);
    }

    @Test
    void thePlayersHit() throws ReflectiveOperationException {
        var legacy = at(0);
        assertTrue(legacy.mcc$entity.isAttackable());
        assertEquals(Map.of("canBeAttackedWithItem", 1), legacy.asked);
    }

    @Test
    void theExplosion() throws ReflectiveOperationException {
        var legacy = at(0);
        assertFalse(legacy.mcc$entity.ignoreExplosion(null));
        assertEquals(Map.of("isImmuneToExplosions", 1), legacy.asked);
    }

    @Test
    void theInvulnerableFlag() throws ReflectiveOperationException {
        var legacy = at(0);
        assertFalse(legacy.mcc$entity.isInvulnerable());
        assertEquals(Map.of("getIsInvulnerable", 1), legacy.asked);
    }

    @Test
    void thePositionFromTheServer() throws ReflectiveOperationException {
        var legacy = at(0);
        legacy.mcc$entity.lerpTo(3, 64, 1, 90, 0, 3);
        assertEquals(Map.of("setPositionAndRotationDirect", 1), legacy.asked);
        assertEquals(new Vec3(3, 64, 1), legacy.mcc$entity.position());
    }

    @Test
    void theStatusEvent() throws ReflectiveOperationException {
        var legacy = at(0);
        legacy.mcc$entity.handleEntityEvent((byte) 100);
        assertEquals(Map.of("handleStatusUpdate", 1), legacy.asked);
    }

    /** In place of the modern method: the web is met once, by the mod's super call. */
    @Test
    void theBlocksItStandsIn() throws ReflectiveOperationException {
        var legacy = at(0);
        var host = legacy.mcc$entity;
        org.kylebeep.legacyconnector.Allocated.set(host, net.minecraft.world.entity.Entity.class, "level", org.kylebeep.legacyconnector.BlocksLevel.of(
                Map.of(new net.minecraft.core.BlockPos(0, 64, 0), net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState())));
        org.kylebeep.legacyconnector.Allocated.set(host, net.minecraft.world.entity.Entity.class, "bb", new net.minecraft.world.phys.AABB(0.1, 64, 0.1, 0.9, 65, 0.9));
        host.fallDistance = 5;
        ((Host) host).inside();
        assertEquals(Map.of("doBlockCollisions", 1), legacy.asked);
        assertEquals(0, host.fallDistance, "caught in the web");
    }

    @Test
    void aRiderTurnsItsView() throws ReflectiveOperationException {
        var mount = at(0);
        var rider = at(5);
        mount.mcc$entity.onPassengerTurned(rider.mcc$entity);
        assertEquals(Map.of("applyOrientationToEntity", 1), mount.asked);
        assertEquals(Map.of(), rider.asked);
    }

    private static SuperCaller at(double x) throws ReflectiveOperationException {
        var unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        // no level, no constructor: only what the hooks read
        var host = (Host) ((sun.misc.Unsafe) unsafeField.get(null)).allocateInstance(Host.class);
        var modern = net.minecraft.world.entity.Entity.class;
        set(modern, "position", host, new Vec3(x, 64, 0));
        set(modern, "blockPosition", host, net.minecraft.core.BlockPos.containing(x, 64, 0));
        set(modern, "chunkPosition", host, new net.minecraft.world.level.ChunkPos(0, 0));
        set(modern, "levelCallback", host, net.minecraft.world.level.entity.EntityInLevelCallback.NULL);
        set(modern, "deltaMovement", host, Vec3.ZERO);
        set(modern, "dimensions", host, net.minecraft.world.entity.EntityDimensions.fixed(1, 1));
        set(modern, "passengers", host, ImmutableList.of());
        var legacy = new SuperCaller(host);
        set(EntityHost1122.class, "legacy", host, legacy);
        legacy.mcc$markHosted(); // as when it spawns
        EntityBridge1122.bind(legacy, host);
        return legacy;
    }

    private static void set(Class<?> owner, String field, Object target, Object value) throws ReflectiveOperationException {
        var f = owner.getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static final class Host extends EntityHost1122 {
        private Host(net.minecraft.world.entity.EntityType<? extends EntityHost1122> type, net.minecraft.world.level.Level level, Entity legacy) {
            super(type, level, legacy);
        }

        @Override
        public boolean isPushable() {
            return true;
        }

        void inside() {
            checkInsideBlocks();
        }

        void place(net.minecraft.world.entity.Entity rider) {
            positionRider(rider, net.minecraft.world.entity.Entity::setPos);
        }
    }
}
