package org.kylebeep.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_17_1.world.structure.ConfiguredStructureFeature1171;
import org.kylebeep.legacyconnector.v1_17_1.world.structure.StructureFeature1171;
import org.kylebeep.legacyconnector.v1_17_1.world.structure.StructureFeatureConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.structure.StructureStartFactory1171;

/**
 * A superflat world's 1.16 structure list: a mod's write of {@code STRUCTURE_FEATURES} (a copy holding its structure) reaches the layer's map, a
 * superflat world lists the features of the structure sets it names (all when it names none), and the sets of the listed, mapped structures join the
 * level's structure sets.
 */
class FlatStructures1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void clear() {
        Structures1165.FLAT_STRUCTURES.clear();
    }

    private static StructureFeature1171<NoneFeatureConfiguration> feature() {
        return new StructureFeature1171<>(NoneFeatureConfiguration.CODEC) {
            @Override
            public StructureStartFactory1171<NoneFeatureConfiguration> getStartFactory() {
                return null;
            }
        };
    }

    private static Holder<StructureSet> set(ConfiguredStructureFeature1171<?> structure, int salt) {
        return Holder.direct(new StructureSet(Holder.direct(structure), new RandomSpreadStructurePlacement(32, 8, RandomSpreadType.LINEAR, salt)));
    }

    @Test
    void aWrittenCopyOfTheMapReachesTheLayersMap() {
        StructureFeature1171<NoneFeatureConfiguration> feature = feature();
        ConfiguredStructureFeature1171<NoneFeatureConfiguration> configured = new ConfiguredStructureFeature1171<>(feature, NoneFeatureConfiguration.INSTANCE);
        Map<Object, Object> copy = new HashMap<>(Structures1165.flatStructureFeatures());
        copy.put(feature, configured);
        Structures1165.setFlatStructureFeatures(copy);
        assertSame(configured, Structures1165.FLAT_STRUCTURES.get(feature));
        assertTrue(Structures1165.flatAllows(configured));
    }

    @Test
    void aStructureThatIsNotMadeYetPlacesNothing() {
        StructureFeature1171<NoneFeatureConfiguration> feature = feature();
        ConfiguredStructureFeature1171<NoneFeatureConfiguration> configured = new ConfiguredStructureFeature1171<>(feature, NoneFeatureConfiguration.INSTANCE);
        // 1.16's map was a HashMap: the put of a field its mod has not written yet went through
        Structures1165.flatStructureFeatures().put(feature, null);
        assertEquals(false, Structures1165.flatAllows(configured));
        Structures1165.setFlatStructureFeatures(new HashMap<>(Structures1165.flatStructureFeatures()));
        assertEquals(false, Structures1165.flatAllows(configured));
    }

    @Test
    void aSuperflatWorldListsTheFeaturesOfTheSetsItNames() {
        StructureFeature1171<NoneFeatureConfiguration> tower = feature(), ruin = feature();
        ConfiguredStructureFeature1171<NoneFeatureConfiguration> towerStructure = new ConfiguredStructureFeature1171<>(tower, NoneFeatureConfiguration.INSTANCE);
        Map<StructureFeature1171<?>, StructureFeatureConfiguration1171> grids = new HashMap<>();
        grids.put(tower, new StructureFeatureConfiguration1171(32, 8, 1));
        grids.put(ruin, new StructureFeatureConfiguration1171(32, 8, 2));
        Map<StructureFeature1171<?>, StructureFeatureConfiguration1171> named = FlatStructures1165.listed(Optional.of(HolderSet.direct(set(towerStructure, 1))), grids);
        assertEquals(Set.of(tower), named.keySet());
        assertEquals(grids.keySet(), FlatStructures1165.listed(Optional.empty(), grids).keySet(), "a world naming no set places every set");
    }

    @Test
    void theSetsOfListedMappedStructuresJoinTheLevel() {
        StructureFeature1171<NoneFeatureConfiguration> tower = feature(), ruin = feature();
        ConfiguredStructureFeature1171<NoneFeatureConfiguration> towerStructure = new ConfiguredStructureFeature1171<>(tower, NoneFeatureConfiguration.INSTANCE);
        ConfiguredStructureFeature1171<NoneFeatureConfiguration> ruinStructure = new ConfiguredStructureFeature1171<>(ruin, NoneFeatureConfiguration.INSTANCE);
        Holder<StructureSet> village = set(new ConfiguredStructureFeature1171<>(feature(), NoneFeatureConfiguration.INSTANCE), 3);
        // the registry's sets hold copies decoded from the data pack, not the objects the mod put in the map
        Holder<StructureSet> towers = set(new ConfiguredStructureFeature1171<>(tower, NoneFeatureConfiguration.INSTANCE), 1);
        Holder<StructureSet> ruins = set(new ConfiguredStructureFeature1171<>(ruin, NoneFeatureConfiguration.INSTANCE), 2);
        Map<StructureFeature1171<?>, ConfiguredStructureFeature1171<?>> flat = Map.of(tower, towerStructure, ruin, ruinStructure);

        List<Holder<StructureSet>> out = FlatStructures1165.withFlatStructures(List.of(village), Set.of(tower), flat, List.of(village, towers, ruins));
        assertEquals(List.of(village, towers), out, "the listed, mapped structure's set joins; an unlisted one does not");
        assertNull(FlatStructures1165.withFlatStructures(List.of(village, towers), Set.of(tower), flat, List.of(village, towers, ruins)), "already there");
        assertNull(FlatStructures1165.withFlatStructures(List.of(village), Set.of(tower), Map.of(), List.of(village, towers)), "not in the superflat map");
        assertFalse(out.contains(ruins));

        // locating: the joined set's placement is listed under its (registry copy of the) structure, once
        Map<net.minecraft.world.level.levelgen.structure.Structure, List<net.minecraft.world.level.levelgen.structure.placement.StructurePlacement>> placements = new HashMap<>();
        FlatStructures1165.addPlacements(placements, List.of(towers, ruins), Set.of(tower), flat);
        FlatStructures1165.addPlacements(placements, List.of(towers), Set.of(tower), flat);
        assertEquals(List.of(towers.value().placement()), placements.get(towers.value().structures().get(0).structure().value()));
        assertEquals(1, placements.size(), "the unlisted structure gets none");
    }
}
