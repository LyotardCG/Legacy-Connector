package org.kylepitcock.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.tileentity.MobSpawnerBaseLogic;
import org.junit.jupiter.api.Test;

/** A mod's own spawner (no vanilla block behind it) keeps its settings itself, starting from 1.7.10's. */
class SpawnerSettings1710Test {
    @Test
    void ownSpawnerKeepsItsSettings() {
        MobSpawnerBaseLogic logic = new MobSpawnerBaseLogic();
        assertEquals(20, MobSpawnerBaseLogic.mcc$get$spawnDelay(logic));
        assertEquals(200, MobSpawnerBaseLogic.mcc$get$minSpawnDelay(logic));
        assertEquals(800, MobSpawnerBaseLogic.mcc$get$maxSpawnDelay(logic));
        assertEquals(4, MobSpawnerBaseLogic.mcc$get$spawnCount(logic));
        assertEquals(6, MobSpawnerBaseLogic.mcc$get$maxNearbyEntities(logic));
        assertEquals(16, MobSpawnerBaseLogic.mcc$get$activatingRangeFromPlayer(logic));
        assertEquals(4, MobSpawnerBaseLogic.mcc$get$spawnRange(logic));
        MobSpawnerBaseLogic.mcc$set$spawnDelay(logic, 798);
        MobSpawnerBaseLogic.mcc$set$spawnRange(logic, 9);
        assertEquals(798, MobSpawnerBaseLogic.mcc$get$spawnDelay(logic));
        assertEquals(9, MobSpawnerBaseLogic.mcc$get$spawnRange(logic));
        assertEquals(4, MobSpawnerBaseLogic.mcc$get$spawnCount(logic));
    }
}
