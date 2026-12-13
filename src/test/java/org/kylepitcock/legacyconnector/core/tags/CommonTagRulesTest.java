package org.kylepitcock.legacyconnector.core.tags;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class CommonTagRulesTest {
    @Test
    void bossGetsTheNeoForgeExclusionTags() {
        assertEquals(Set.of("c:bosses", "c:capturing_not_supported", "c:teleporting_not_supported"), CommonTagRules.entityTags(true, null, false, false));
        assertTrue(CommonTagRules.entityTags(false, null, false, false).isEmpty());
        assertTrue(CommonTagRules.entityTags(false, "UNDEFINED", false, false).isEmpty());
    }

    @Test
    void creatureAttributesMapToVanillaCategories() {
        assertEquals(Set.of("minecraft:undead"), CommonTagRules.entityTags(false, "UNDEAD", false, false));
        assertEquals(Set.of("minecraft:arthropod"), CommonTagRules.entityTags(false, "ARTHROPOD", false, false));
        assertEquals(Set.of("minecraft:illager"), CommonTagRules.entityTags(false, "ILLAGER", false, false));
        assertEquals(Set.of("minecraft:aquatic", "minecraft:can_breathe_under_water"), CommonTagRules.entityTags(false, null, true, true));
        assertEquals(Set.of("minecraft:can_breathe_under_water"), CommonTagRules.entityTags(false, null, false, true));
    }

    @Test
    void foodOreNames() {
        assertEquals("c:foods/fruit", CommonTagRules.foodTagFor("listAllfruit"));
        assertEquals("c:foods/vegetable", CommonTagRules.foodTagFor("listAllveggie"));
        assertEquals("c:foods/raw_meat", CommonTagRules.foodTagFor("listAllmeatraw"));
        assertEquals("c:foods/raw_meat", CommonTagRules.foodTagFor("listAllporkraw"));
        assertEquals("c:foods/cooked_meat", CommonTagRules.foodTagFor("listAllbeefcooked"));
        assertEquals("c:foods/raw_fish", CommonTagRules.foodTagFor("listAllfishraw"));
        assertEquals("c:foods/cooked_fish", CommonTagRules.foodTagFor("listAllfishcooked"));
        assertEquals("c:foods/bread", CommonTagRules.foodTagFor("foodBread"));
        assertNull(CommonTagRules.foodTagFor("listAllgrain"));
        assertNull(CommonTagRules.foodTagFor("listAlltoolraw"));
        assertNull(CommonTagRules.foodTagFor("foodstuff"));
        assertNull(CommonTagRules.foodTagFor("ingotCopper"));
        assertNull(CommonTagRules.foodTagFor("cropWheat"));
    }

    @Test
    void fluidTagsNeverTouchWaterOrLava() {
        assertEquals(Set.of("c:gaseous"), CommonTagRules.fluidTags("steam", true));
        assertEquals(Set.of("c:milk"), CommonTagRules.fluidTags("milk", false));
        assertEquals(Set.of("c:experience"), CommonTagRules.fluidTags("xpjuice", false));
        assertEquals(Set.of("c:honey"), CommonTagRules.fluidTags("honey", false));
        assertTrue(CommonTagRules.fluidTags("creosote", false).isEmpty());
        for (String n : List.of("water", "lava", "milk", "steam")) {
            assertTrue(CommonTagRules.fluidTags(n, true).stream().noneMatch(t -> t.startsWith("minecraft:")));
        }
    }

    @Test
    void tagFilesAddInsteadOfReplacing() {
        Map<String, Supplier<byte[]>> out = new LinkedHashMap<>();
        byte[] first = "{\"replace\":false,\"values\":[\"a:one\"]}".getBytes(StandardCharsets.UTF_8);
        out.put("data/c/tags/item/foods.json", () -> first);
        TagFiles.add(out, "item", "c:foods", List.of("a:two", "a:one"));
        assertEquals(Set.of("a:one", "a:two"), TagFiles.read(out, "item", "c:foods"));
        TagFiles.add(out, "item", "c:foods", List.of("a:three"));
        assertEquals(3, TagFiles.read(out, "item", "c:foods").size());
        TagFiles.add(out, "entity_type", "c:bosses", List.of());
        assertTrue(out.containsKey("data/c/tags/entity_type/bosses.json"));
        assertTrue(TagFiles.read(out, "entity_type", "c:bosses").isEmpty());
    }
}
