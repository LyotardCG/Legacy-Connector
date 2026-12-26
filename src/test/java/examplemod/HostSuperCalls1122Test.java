package examplemod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityFireball;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import org.kylebeep.legacyconnector.v1_12_2.entity.EntityHost1122;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod's override that calls super reaches the vanilla method once; it is not asked again through the host. In a mod-like package: layer classes are no overrides. */
class HostSuperCalls1122Test {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static EntityHost1122 host() throws ReflectiveOperationException {
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        return (EntityHost1122) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(EntityHost1122.class);
    }

    private static void link(EntityHost1122 host, CallsSuper legacy) throws ReflectiveOperationException {
        var field = EntityHost1122.class.getDeclaredField("legacy");
        field.setAccessible(true);
        field.set(host, legacy);
        legacy.mcc$markHosted();
    }

    @Test
    void velocityPacketRunsTheOverrideOnce() throws ReflectiveOperationException {
        var host = host();
        var legacy = new CallsSuper(host);
        link(host, legacy);
        host.lerpMotion(1.0, 2.0, 3.0);
        assertEquals(1, legacy.velocity);
        assertEquals(new Vec3(1.0, 2.0, 3.0), host.getDeltaMovement());
    }

    @Test
    void pickAndControllerRunTheOverrideOnce() throws ReflectiveOperationException {
        var host = host();
        var legacy = new CallsSuper(host);
        link(host, legacy);
        host.getPickResult();
        assertEquals(1, legacy.picked);
        assertNull(host.getControllingPassenger());
        assertEquals(1, legacy.controller);
    }

    public static class CallsSuper extends EntityFireball {
        int velocity, picked, controller;

        CallsSuper(EntityHost1122 host) {
            super(host);
        }

        @Override
        public void setVelocity(double x, double y, double z) {
            velocity++;
            super.setVelocity(x, y, z);
        }

        @Override
        public ItemStack getPickedResult(RayTraceResult target) {
            picked++;
            return super.getPickedResult(target);
        }

        @Override
        public legacyconnector.v1_12_2.net.minecraft.entity.Entity getControllingPassenger() {
            controller++;
            return super.getControllingPassenger();
        }

        @Override
        public void onImpact(RayTraceResult result) {
        }
    }
}
