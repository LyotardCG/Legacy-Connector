package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.Entity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_12_2.entity.EntityHost1122;
import org.kylebeep.legacyconnector.v1_12_2.entity.MobHost1122;
import org.kylebeep.legacyconnector.v1_7_10.entity.LegacyMobHost;

/** The game asks a host whether it lets its rider go under water: a living mount of a mod does, unless the mod's own method says otherwise. */
class DismountInWaterTest {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void mountsOf1710() throws ReflectiveOperationException {
        check(true, LegacyMobHost.class, testmod1710.WaterMounts1710.Pony.class);
        check(false, LegacyMobHost.class, testmod1710.WaterMounts1710.SeaPony.class);
    }

    @Test
    void mountsOf1122() throws ReflectiveOperationException {
        check(true, MobHost1122.class, testmod1122.WaterMounts1122.Pony.class);
        check(false, MobHost1122.class, testmod1122.WaterMounts1122.SeaPony.class);
        check(false, EntityHost1122.class, testmod1122.HookEntity.class);
    }

    @Test
    void theRuleBeganWith16() {
        for (String v : List.of("1.0", "1.1", "1.2.5", "1.3.2", "1.4.7", "1.5.2")) assertEquals(false, WaterMounts.letsGo(v), v);
        for (String v : List.of("1.6.4", "1.7.2", "1.7.10", "")) assertEquals(true, WaterMounts.letsGo(v), v);
    }

    private static void check(boolean dismounts, Class<? extends Entity> hostClass, Class<?> mount) throws ReflectiveOperationException {
        var unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        var unsafe = (sun.misc.Unsafe) unsafeField.get(null);
        var host = (Entity) unsafe.allocateInstance(hostClass);
        var passengers = Entity.class.getDeclaredField("passengers");
        passengers.setAccessible(true);
        passengers.set(host, ImmutableList.of());
        var legacy = hostClass.getDeclaredField("legacy");
        legacy.setAccessible(true);
        legacy.set(host, unsafe.allocateInstance(mount));
        assertEquals(dismounts, host.dismountsUnderwater(), mount.getName());
    }
}
