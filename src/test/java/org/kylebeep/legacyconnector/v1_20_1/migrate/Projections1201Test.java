package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.common.collect.ImmutableList;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool.Projection;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A projection a mod adds is a constant like the game's: found by its id, and saved and read with a started structure. */
class Projections1201Test {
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
    void theCodecKnowsIt() {
        Projection path = Projections1201.create("TEST_PATH", "test:path", ImmutableList.of());
        assertSame(path, Projections1201.create("TEST_PATH", "test:path", ImmutableList.of()));
        assertSame(path, Projection.byName("test:path"));
        JsonElement saved = Projection.CODEC.encodeStart(JsonOps.INSTANCE, path).getOrThrow();
        assertEquals("test:path", saved.getAsString());
        assertSame(path, Projection.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
        assertSame(Projection.RIGID, Projection.byName("rigid"));
    }
}
