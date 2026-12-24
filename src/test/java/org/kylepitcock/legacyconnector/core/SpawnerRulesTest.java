package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SpawnerRulesTest {
    private final Predicate<EntityType<?>> original = SpawnerRules.hosted;

    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach void restore() {
        SpawnerRules.hosted = original;
    }

    @Test void hostedLegacyTypesSkipTheGamesPreChecksOthersKeepThem() {
        SpawnerRules.hosted = t -> t == EntityType.ZOMBIE;
        assertFalse(SpawnerRules.preChecksApply(EntityType.ZOMBIE));
        assertTrue(SpawnerRules.preChecksApply(EntityType.SKELETON));
        assertTrue(SpawnerRules.preChecksApply(null));
    }

    @Test void aVanillaTypeIsNotHosted() {
        assertTrue(SpawnerRules.preChecksApply(EntityType.ZOMBIE));
        assertTrue(SpawnerRules.preChecksApply(EntityType.COW));
    }
}
