package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.stats.StatBasic;
import legacyconnector.v1_12_2.net.minecraft.stats.StatisticsManager;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import net.minecraft.stats.StatsCounter;
import org.junit.jupiter.api.Test;

class ModStats1122Test {
    private static final StatBasic DAY = new StatBasic("stat.test.contractDay", new TextComponentString("day"));

    @Test
    void theServersValueOfAModsStatisticIsReadOnTheClient() throws Exception {
        StatsCounter client = new StatsCounter();
        assertEquals(0, StatisticsManager.mcc$of(client).readStat(DAY));
        ModStats1122.received(client, ModStats1122.encode(Map.of("stat.test.contractDay", 7, "stat.test.other", 1)));
        assertEquals(7, StatisticsManager.mcc$of(client).readStat(DAY), "each getStatFileWriter() call makes a new view");
        assertEquals(0, StatisticsManager.mcc$of(new StatsCounter()).readStat(DAY), "another counter has its own");
    }

    @Test
    void whatAScreenSetsOnTheClientStays() {
        StatsCounter client = new StatsCounter();
        StatisticsManager.mcc$of(client).unlockAchievement(null, DAY, 3);
        assertEquals(3, StatisticsManager.mcc$of(client).readStat(DAY));
        StatisticsManager.mcc$of(client).increaseStat(null, DAY, 2);
        assertEquals(5, StatisticsManager.mcc$of(client).readStat(DAY));
    }
}
