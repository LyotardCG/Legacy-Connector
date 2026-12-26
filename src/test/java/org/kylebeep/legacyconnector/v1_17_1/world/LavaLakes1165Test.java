package org.kylebeep.legacyconnector.v1_17_1.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The lava lake decorator: until 1.16 it chose chunk, square and height itself, in 1.17 it was the sea level rule alone. */
class LavaLakes1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theOldFormPlacesTheWholeLake() {
        var config = new ChanceDecoratorConfiguration1171(80);
        assertEquals(List.of(RarityFilter.class, InSquarePlacement.class, HeightRangePlacement.class, Placements1171.BelowSeaLevelOr.class),
                FeatureDecorator1171.LAVA_LAKE_1165.configured(config).modifiers().stream().map(Object::getClass).toList());
        assertEquals(List.of(Placements1171.BelowSeaLevelOr.class), FeatureDecorator1171.LAVA_LAKE.configured(config).modifiers().stream().map(Object::getClass).toList());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void magmaCountsItselfOnlyUntil115() {
        assertEquals(1, FeatureDecorator1171.MAGMA.configured(NoneDecoratorConfiguration1171.INSTANCE).modifiers().size());
        var old = new org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyFrequency1152(4);
        assertEquals(3, ((FeatureDecorator1171) FeatureDecorator1171.MAGMA).configured(old).modifiers().size());
    }

    @Test
    void aLakeAboveTheSeaIsRare() {
        var rule = new Placements1171.BelowSeaLevelOr(10, Optional.empty());
        RandomSource random = RandomSource.create(5);
        int above = 0;
        for (int i = 0; i < 1000; i++) {
            assertTrue(rule.keeps(random, 62, 63));
            if (rule.keeps(random, 63, 63)) above++;
        }
        assertTrue(above > 60 && above < 140, "kept " + above);
    }
}
