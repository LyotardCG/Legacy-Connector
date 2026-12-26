package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.WatchfulMobs1122;

/** Which mobs of a mod keep a player awake, which armour stands a potion hits, and who answers for the chunks of a mod's own world. */
class KeepsAwake1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static boolean keepsAwake(Entity mob) {
        return HostForwards1122.keepsAwake(mob, null);
    }

    @Test
    void hostileMobsDoUnlessTheySayOtherwise() throws Exception {
        assertTrue(keepsAwake(Allocated.of(WatchfulMobs1122.Brute.class)));
        assertFalse(keepsAwake(Allocated.of(WatchfulMobs1122.Sleepy.class)));
        assertFalse(keepsAwake(Allocated.of(WatchfulMobs1122.Herd.class)));
        assertFalse(keepsAwake(null));
        var pigman = Allocated.of(WatchfulMobs1122.Pigman.class);
        assertFalse(keepsAwake(pigman));
        pigman.angry = true;
        assertTrue(keepsAwake(pigman));
    }

    @Test
    void noArmourStandIsHitByAPotion() throws Exception {
        assertEquals(false, HostForwards1122.hitByPotions(Allocated.of(WatchfulMobs1122.Rack.class)));
        assertEquals(true, HostForwards1122.hitByPotions(Allocated.of(WatchfulMobs1122.SplashRack.class)));
    }

    @Test
    void aModsOwnWorldAnswersForItsChunks() throws Exception {
        var world = Allocated.of(WatchfulMobs1122.OwnWorld.class);
        assertTrue(world.isBlockLoaded(new BlockPos(16, 5, -1)));
        assertTrue(world.isBlockLoaded(new BlockPos(31, 5, -16), false));
        assertFalse(world.isBlockLoaded(new BlockPos(15, 5, -1)));
        assertTrue(world.isAreaLoaded(new BlockPos(24, 5, -8), 7));
        assertFalse(world.isAreaLoaded(new BlockPos(24, 5, -8), 9));
        assertFalse(world.isAreaLoaded(new BlockPos(24, 300, -8), 7), "above the world");
    }
}
