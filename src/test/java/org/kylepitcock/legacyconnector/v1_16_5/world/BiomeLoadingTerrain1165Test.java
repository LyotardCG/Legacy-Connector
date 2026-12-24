package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.DepthAverageConfiguration1165;

/**
 * r21 layer rows: 1.16 Forge {@code BiomeLoadingEvent} depth and scale (Biomes1165, BiomeTerrain1165, Terrain1165), 1.16's
 * {@code DepthAverageConfig.CODEC}.
 */
class BiomeLoadingTerrain1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aDepthSetWhileBiomesLoadReachesTheTerrainWhenTheRandomStateIsBuilt() {
        String id = "testmod:raised_plains";
        List<Terrain1165.Entry> decoded = List.of(new Terrain1165.Entry(id, 0.125F, 0.05F, 0, 0, 0, 0, 0),
                new Terrain1165.Entry("testmod:untouched", -1.0F, 0.1F, 0, 0, 0, 0, 0));
        assertSame(decoded, Terrain1165.current(decoded), "nothing set: the list is kept");
        BiomeTerrain1165.setTerrain(id, 1.5F, Float.NaN);   // setDepth(1.5) in BiomeLoadingEvent
        List<Terrain1165.Entry> now = Terrain1165.current(decoded);
        assertEquals(1.5F, now.get(0).depth());
        assertEquals(0.05F, now.get(0).scale(), "scale not set: the decoded one");
        assertSame(decoded.get(1), now.get(1));
        assertEquals(1.5F, BiomeTerrain1165.depth(id), "getDepth answers what was set");
        BiomeTerrain1165.setTerrain(id, Float.NaN, 0.4F);
        assertEquals(0.4F, Terrain1165.current(decoded).get(0).scale());
        assertEquals(1.5F, Terrain1165.current(decoded).get(0).depth());
    }

    @Test
    void depthAverageCodecReadsAndWrites116Fields() {
        JsonObject json = new JsonObject();
        json.addProperty("baseline", 16);
        json.addProperty("spread", 16);
        DepthAverageConfiguration1165 config = DepthAverageConfiguration1165.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(16, config.baseline);
        assertEquals(16, config.spread);
        assertEquals(json, DepthAverageConfiguration1165.CODEC.encodeStart(JsonOps.INSTANCE, config).getOrThrow());
    }
}
