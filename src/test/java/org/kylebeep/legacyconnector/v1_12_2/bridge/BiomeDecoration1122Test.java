package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.OwnDecorator1122;

/** Two generation workers decorate chunks of one mod biome: each chunk gets its decoration, though the biome has one decorator object. */
class BiomeDecoration1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        PopulationEvents1122Test.bootstrap();
    }

    @Test
    void bothChunksAreDecorated() throws Exception {
        var biome = new OwnDecorator1122();
        var a = new BlockPos(0, 0, 0);
        var b = new BlockPos(160, 0, 0);
        var first = CompletableFuture.runAsync(() -> LegacyBiomes1122.decorateLocked(biome, null, new Random(1), a));
        assertTrue(biome.underWay.await(10, TimeUnit.SECONDS));
        var second = CompletableFuture.runAsync(() -> LegacyBiomes1122.decorateLocked(biome, null, new Random(2), b));
        // time for the second worker to arrive while the first is still at it
        try {
            second.get(300, TimeUnit.MILLISECONDS);
        } catch (java.util.concurrent.TimeoutException waiting) {
            // it stands in line
        }
        biome.goOn.countDown();
        first.get(20, TimeUnit.SECONDS);
        second.get(20, TimeUnit.SECONDS);
        assertEquals(Set.of(a, b), biome.done);
    }
}
