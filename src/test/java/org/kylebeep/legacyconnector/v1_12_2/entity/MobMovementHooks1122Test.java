package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The modern mob asks the mod's class for its drag in water, its swimming sound and its wing beats. */
class MobMovementHooks1122Test {
    private static sun.misc.Unsafe unsafe;

    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        unsafe = (sun.misc.Unsafe) unsafeField.get(null);
    }

    @Test
    void theModsHooksAnswer() throws ReflectiveOperationException {
        var host = (MobHost1122) unsafe.allocateInstance(MobHost1122.class);
        var legacy = MobHost1122.class.getDeclaredField("legacy");
        legacy.setAccessible(true);
        legacy.set(host, unsafe.allocateInstance(testmod1122.HookMob.class));

        assertEquals(0.96F, host.getWaterSlowDown());
        assertSame(SoundEvents.EMPTY, host.getSwimSound(), "a mod's null is silence");

        host.moveDist = 2.0F;
        assertTrue(host.isFlapping());
        host.onFlap();
        assertFalse(host.isFlapping(), "the next beat is where playFlySound said");
        host.moveDist = 5.5F;
        assertTrue(host.isFlapping());
    }
}
