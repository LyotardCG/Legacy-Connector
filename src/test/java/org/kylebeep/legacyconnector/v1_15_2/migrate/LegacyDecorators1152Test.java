package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.List;
import java.util.Random;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_17_1.world.DecorationContext1171;
import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.Placements1171;

/** A decorator a mod makes itself places as the game's constant of that kind; one with its own positions is asked for them. */
class LegacyDecorators1152Test {
    @BeforeAll
    static void boot() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    public static class Own extends LegacyDecorators1152.CountRange {
        @Override
        public Stream<BlockPos> getPositions(DecorationContext1171 context, Random random, DecoratorConfiguration1171 config, BlockPos pos) {
            return Stream.of(pos);
        }
    }

    private static List<Class<?>> kinds(List<PlacementModifier> modifiers) {
        return modifiers.stream().<Class<?>>map(Object::getClass).toList();
    }

    @Test
    @SuppressWarnings("unchecked")
    void placesLikeTheConstant() {
        var config = new LegacyCountRange1152(20, 0, 0, 64);
        var constant = LegacyDecorator1152.field("COUNT_RANGE").configured(config).modifiers();
        assertEquals(kinds(constant), kinds(new LegacyDecorators1152.CountRange().configured(config).modifiers()));
        assertEquals(kinds(constant), kinds(new LegacyDecorators1152.CountRange(d -> config).configured(config).modifiers()));
        assertEquals(3, new LegacyDecorators1152.CountDepthAverage().configured(new LegacyDepthAverage1152(1, 16, 16)).modifiers().size());
    }

    @Test
    void ownPositionsAreAsked() {
        var modifiers = new Own().configured(new LegacyCountRange1152(20, 0, 0, 64)).modifiers();
        assertEquals(1, modifiers.size());
        assertInstanceOf(Placements1171.ModDecorator.class, modifiers.get(0));
        // 1.15's new ConfiguredDecorator(decorator, config) is the same thing
        modifiers = new org.kylebeep.legacyconnector.v1_17_1.world.ConfiguredDecorator1171(new Own(), new LegacyCountRange1152(20, 0, 0, 64)).modifiers();
        assertInstanceOf(Placements1171.ModDecorator.class, modifiers.get(0));
        assertEquals(3, new org.kylebeep.legacyconnector.v1_17_1.world.ConfiguredDecorator1171(LegacyDecorator1152.field("COUNT_HEIGHTMAP_32"),
                new LegacyFrequency1152(4)).modifiers().size());
    }
}
