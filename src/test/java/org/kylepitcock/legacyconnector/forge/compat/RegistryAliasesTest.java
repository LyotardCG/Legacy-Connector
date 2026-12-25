package org.kylepitcock.legacyconnector.forge.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Pairing of the server's legacy ids with this client's ({@link RegistryAliases#pair}). */
class RegistryAliasesTest {
    private static ResourceLocation id(String path) {
        return new ResourceLocation("m", path);
    }

    private static Map<ResourceLocation, ResourceLocation> pair(Set<ResourceLocation> theirs, Map<ResourceLocation, ResourceLocation> theirAliases,
            Set<ResourceLocation> ours, Map<ResourceLocation, ResourceLocation> ourAliases) {
        return RegistryAliases.pair(theirs, theirAliases, () -> ours, x -> ourAliases.getOrDefault(x, x));
    }

    @Test
    void differentNamesMeetAtTheDerivedId() {
        assertEquals(Map.of(id("spawn_2"), id("spawn_boar")), pair(Set.of(id("spawn_2"), id("stone")), Map.of(id("egg_12"), id("spawn_2")),
                Set.of(id("spawn_boar"), id("stone")), Map.of(id("egg_12"), id("spawn_boar"))));
    }

    @Test
    void numberedIdThereNamedHereAndTheOtherWay() {
        assertEquals(Map.of(id("egg_12"), id("spawn_boar")), pair(Set.of(id("egg_12")), Map.of(), Set.of(id("spawn_boar")), Map.of(id("egg_12"), id("spawn_boar"))));
        assertEquals(Map.of(id("spawn_boar"), id("egg_12")), pair(Set.of(id("spawn_boar")), Map.of(id("egg_12"), id("spawn_boar")), Set.of(id("egg_12")), Map.of()));
    }

    @Test
    void sameNamesSwappedBetweenSubtypes() {
        assertEquals(Map.of(id("a"), id("b"), id("b"), id("a")), pair(Set.of(id("a"), id("b")), Map.of(id("egg_1"), id("a"), id("egg_2"), id("b")),
                Set.of(id("a"), id("b")), Map.of(id("egg_1"), id("b"), id("egg_2"), id("a"))));
    }

    @Test
    void agreeingSidesAndUnknownContentAreLeftAlone() {
        assertEquals(Map.of(), pair(Set.of(id("a"), id("other")), Map.of(id("egg_1"), id("a")), Set.of(id("a")), Map.of(id("egg_1"), id("a"))));
        // "b" is another entry of the server's that keeps its name: nothing may be moved onto it
        assertEquals(Map.of(), pair(Set.of(id("a"), id("b")), Map.of(id("egg_1"), id("a")), Set.of(id("b")), Map.of(id("egg_1"), id("b"))));
    }
}
