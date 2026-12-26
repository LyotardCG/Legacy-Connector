package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A rider that leaves a mod's mount is gone from the mount's riders, whatever the mod's {@code removePassenger} does. It stayed listed when the override
 * called the default: the mount then rode its former rider, both held each other, and the game followed the circle until the stack overflowed.
 */
class RemovePassenger1122Test {
    /** A host without a world. */
    public static class Host extends EntityHost1122 {
        private Host() {
            super(null, null, null);
        }

        @Override
        public void gameEvent(Holder<GameEvent> event, Entity entity) {
        }
    }

    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void theDefaultTakesTheRiderOff() throws ReflectiveOperationException {
        Host kite = host(testmod1122.Mounts1122.Kite::new);
        leaves(kite);
        assertEquals(1, ((testmod1122.Mounts1122.Kite) kite.mcc$legacy()).removed);
    }

    @Test
    void anOverrideWithoutTheDefaultKeepsNoRider() throws ReflectiveOperationException {
        leaves(host(testmod1122.Mounts1122.Sticky::new));
    }

    /** 1.12.2: the rider's y is the vehicle's plus three quarters of the vehicle's height plus the rider's own offset. */
    @Test
    void aRiderWithItsOwnOffsetSitsWhere1122PutIt() throws ReflectiveOperationException {
        Host kite = host(testmod1122.Mounts1122.Kite::new), carrier = host(testmod1122.HookEntity::new), plain = host(testmod1122.HookEntity::new);
        for (Host h : List.of(kite, carrier, plain)) {
            set(Entity.class, h, "position", net.minecraft.world.phys.Vec3.ZERO);
            set(Entity.class, h, "dimensions", net.minecraft.world.entity.EntityDimensions.fixed(0.6F, 1.8F));
        }
        double seat = carrier.getPassengerRidingPosition(kite).y;
        assertEquals(1.8 * 0.75 - 1.0, seat - kite.getVehicleAttachmentPoint(carrier).y, 1.0E-6);
        assertEquals(0.0, plain.getVehicleAttachmentPoint(carrier).y, 1.0E-6);
    }

    private static void leaves(Host mount) throws ReflectiveOperationException {
        Host rider = host(testmod1122.HookEntity::new);
        set(Entity.class, rider, "vehicle", mount);
        set(Entity.class, mount, "passengers", ImmutableList.of(rider));
        // as Entity.removeVehicle does it: the vehicle is cleared first
        set(Entity.class, rider, "vehicle", null);
        mount.removePassenger(rider);
        assertFalse(mount.hasPassenger(rider));
        // now the mount rides its former rider: one direction only
        set(Entity.class, mount, "vehicle", rider);
        set(Entity.class, rider, "passengers", ImmutableList.of(mount));
        int riders = 0;
        for (Entity e : rider.getIndirectPassengers()) if (e != null) riders++;
        assertEquals(1, riders);
        assertTrue(rider.hasPassenger(mount));
    }

    private static Host host(Function<Entity, legacyconnector.v1_12_2.net.minecraft.entity.Entity> legacy) throws ReflectiveOperationException {
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        Host host = (Host) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(Host.class);
        set(Entity.class, host, "passengers", ImmutableList.of());
        set(EntityHost1122.class, host, "legacy", legacy.apply(host));
        return host;
    }

    private static void set(Class<?> owner, Object target, String field, Object value) throws ReflectiveOperationException {
        var f = owner.getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
