package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.19.2's LootContext constructor without a level (a recipe viewer's random context, made in a static initializer) builds. */
class LegacyLootContext1192Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void withoutALevel() {
        RandomSource random = RandomSource.create(1);
        var ctx = new LegacyLootContext1192(random, 2.5f, null, null, null, new java.util.IdentityHashMap<>(), new java.util.HashMap<>());
        assertEquals(2.5f, ctx.getLuck());
        assertEquals(random, ctx.getRandom());
        assertNotNull(Loot1192.newContext(random, 0f, null, null, null, null, null));
    }
}
