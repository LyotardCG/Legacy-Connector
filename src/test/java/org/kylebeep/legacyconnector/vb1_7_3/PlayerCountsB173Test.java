package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.vb1_7_3.net.minecraft.stat.Stats;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.StatsCounter;
import net.minecraft.world.entity.Entity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

class PlayerCountsB173Test {
    @BeforeAll static void boot() {
        GameForTests.boot();
    }

    /** {@code PlayerStats.get}: the jumps the game counted, and what a mod counted before this tick's hook. */
    @Test void theServersNumbersAreRead() throws Exception {
        var player = Allocated.of(ServerPlayer.class);
        var counter = Allocated.of(ServerStatsCounter.class);
        var numbers = new it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap<net.minecraft.stats.Stat<?>>();
        Allocated.set(counter, StatsCounter.class, "stats", numbers);
        Allocated.set(player, ServerPlayer.class, "stats", counter);
        Allocated.set(player, Entity.class, "persistentData", new net.minecraft.nbt.CompoundTag());
        var jumps = Stats.getStatById(2010);
        numbers.put(StatisticsB173.nativeStat(jumps), 7);
        assertEquals(7, AdvancementsB173.count(player, jumps));
        var own = new legacyconnector.vb1_7_3.net.minecraft.stat.Stat(912345, "mod.count");
        assertEquals(0, AdvancementsB173.count(player, own));
        AdvancementsB173.count(player.getPersistentData(), own.mcc$namespace + ":" + own.id, 3);
        assertEquals(3, AdvancementsB173.count(player, own));
    }

    /** One player's timer changes the world only while nobody else is in it. */
    @Test void aTimerCountsForALonePlayer() {
        assertTrue(TimerB173.alone(true, false));
        assertFalse(TimerB173.alone(true, true));
        assertFalse(TimerB173.alone(false, false));
    }
}
