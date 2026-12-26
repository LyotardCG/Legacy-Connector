package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.HostHooks1122;
import testmod1122.OwnHooks;

/** Methods of a 1.12.2 mob that nothing asked: the host asks them when the mod declares them, and keeps the game's answer when it does not. */
class MobHookForwards1122Test {
    private static sun.misc.Unsafe unsafe;

    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        GameForTests.boot();
        var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        unsafe = (sun.misc.Unsafe) field.get(null);
    }

    @Test
    void theHostAsksTheModsMethods() throws ReflectiveOperationException {
        var ghost = (HostHooks1122.Ghost) unsafe.allocateInstance(HostHooks1122.Ghost.class);
        var host = (MobHost1122) unsafe.allocateInstance(MobHost1122.class);
        unsafe.putObject(host, unsafe.objectFieldOffset(MobHost1122.class.getDeclaredField("legacy")), ghost);
        assertTrue(host.displayFireAnimation());
        assertEquals(77, host.getMaxFallDistance());
        assertEquals(false, HostForwards1122.inWater(ghost, () -> {}));
        host.setLastHurtByMob(null);
        assertEquals(1, ghost.attackers);
        assertNull(host.getLastHurtByMob());
    }

    private static <T extends legacyconnector.v1_12_2.net.minecraft.entity.Entity> T hosted(Class<T> type) throws ReflectiveOperationException {
        var legacy = type.cast(unsafe.allocateInstance(type));
        var host = (MobHost1122) unsafe.allocateInstance(MobHost1122.class);
        unsafe.putObject(host, unsafe.objectFieldOffset(MobHost1122.class.getDeclaredField("legacy")), legacy);
        legacy.mcc$entity = host;
        return legacy;
    }

    /** The old game went by the inWater field, not by the answer. */
    @Test
    void theFieldDecidesWhetherTheMobIsInWater() throws ReflectiveOperationException {
        var pirate = (HostHooks1122.Pirate) unsafe.allocateInstance(HostHooks1122.Pirate.class);
        pirate.wet = true;
        assertEquals(true, HostForwards1122.inWater(pirate, () -> {}));
        pirate.wet = false;
        assertEquals(false, HostForwards1122.inWater(pirate, () -> {}));
        var silent = (HostHooks1122.SaysWet) unsafe.allocateInstance(HostHooks1122.SaysWet.class);
        assertEquals(false, HostForwards1122.inWater(silent, () -> {}));
    }

    /** A move of a mob that is not in water asks the mod's method, and never looks for water past it. */
    @Test
    void aMoveAsksTheModForWater() throws ReflectiveOperationException {
        var ghost = (HostHooks1122.Ghost) unsafe.allocateInstance(HostHooks1122.Ghost.class);
        var host = (MobHost1122) unsafe.allocateInstance(MobHost1122.class);
        unsafe.putObject(host, unsafe.objectFieldOffset(MobHost1122.class.getDeclaredField("legacy")), ghost);
        unsafe.putObject(host, unsafe.objectFieldOffset(MobHost1122.class.getDeclaredField("hooks")), new HookState1122());
        host.checkFallDamage(-0.5D, false, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), net.minecraft.core.BlockPos.ZERO);
        assertEquals(1, ghost.waterAsked);
        assertFalse(host.isInWater());
        assertEquals(0.5F, host.fallDistance);
    }

    @Test
    void theModsRevengeRunsOnce() throws ReflectiveOperationException {
        var keeper = hosted(HostHooks1122.Grudge.class);
        keeper.setRevengeTarget(null);
        assertEquals(1, keeper.attackers);
        // a write of the field asks nobody
        legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase.mcc$set$revengeTarget(keeper, null);
        assertEquals(1, keeper.attackers);
        ((MobHost1122) keeper.mcc$entity).setLastHurtByMob(null);
        assertEquals(2, keeper.attackers);
    }

    @Test
    void aModThatSaysNothingKeepsTheGamesAnswers() throws ReflectiveOperationException {
        var plain = (OwnHooks.SoftMob) unsafe.allocateInstance(OwnHooks.SoftMob.class);
        assertNull(HostForwards1122.rendersOnFire(plain));
        assertNull(HostForwards1122.splashSound(plain));
        assertNull(HostForwards1122.inWater(plain, () -> {}));
        assertNull(HostForwards1122.maxFall(plain));
        assertFalse(HostForwards1122.revenge(plain, null));
    }
}
