package org.kylepitcock.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Fixtures (not mod files) for data that fails a whole 1.21.1 registry or file load: found by the codec census (Census1201). */
class RegistryKillersTest {
    private static List<DataConverter1201.Out> run(String path, String json) {
        return DataConverter1201.convert(path, json.getBytes(StandardCharsets.UTF_8), new DataConverter1201.Stats());
    }

    private static String text(List<DataConverter1201.Out> outs) {
        return new String(outs.get(0).data(), StandardCharsets.UTF_8);
    }

    @Test
    void templatePoolWeightsOver150AreScaled() {
        String json = "{\"fallback\":\"minecraft:empty\",\"elements\":[{\"weight\":300,\"element\":{\"element_type\":\"minecraft:empty_pool_element\"}},"
                + "{\"weight\":24,\"element\":{\"element_type\":\"minecraft:empty_pool_element\"}}]}";
        String out = text(run("data/m/worldgen/template_pool/p.json", json));
        assertTrue(out.contains("\"weight\":150"), out);
        assertTrue(out.contains("\"weight\":12"), out);
    }

    @Test
    void templatePoolWithinRangeIsUntouched() {
        String json = "{\"elements\":[{\"weight\":100,\"element\":{\"element_type\":\"minecraft:empty_pool_element\"}}]}";
        assertTrue(text(run("data/m/worldgen/template_pool/p.json", json)).contains("\"weight\":100"));
    }

    @Test
    void tagWrittenIntoRegistryFolderIsDropped() {
        assertTrue(run("data/m/painting_variant/x.json", "{\"replace\":false,\"values\":[\"m:x\"]}").isEmpty());
        assertFalse(run("data/m/damage_type/x.json", "{\"message_id\":\"x\",\"scaling\":\"never\",\"exhaustion\":0.1}").isEmpty());
    }

    @Test
    void invalidTextColorsOfAdvancementDisplayAreRemoved() {
        String json = "{\"display\":{\"title\":{\"translate\":\"t\",\"color\":\"\"},\"description\":{\"text\":\"d\",\"color\":\"green\"},"
                + "\"icon\":{\"item\":\"minecraft:stone\"}},\"criteria\":{\"c\":{\"trigger\":\"minecraft:impossible\"}}}";
        String out = text(run("data/m/advancements/a.json", json));
        assertFalse(out.contains("\"color\":\"\""), out);
        assertTrue(out.contains("\"color\":\"green\""), out);
    }

    @Test
    void setLoreGetsMode() {
        String json = "{\"pools\":[{\"rolls\":1,\"entries\":[{\"type\":\"minecraft:item\",\"name\":\"minecraft:stone\",\"functions\":"
                + "[{\"function\":\"minecraft:set_lore\",\"lore\":[{\"text\":\"x\"}]}]}]}]}";
        assertTrue(text(run("data/m/loot_tables/a.json", json)).contains("\"mode\":\"append\""));
    }

    @Test
    void itemModifierCopyNbtBecomesCopyCustomData() {
        String out = text(run("data/m/item_modifiers/a.json", "{\"function\":\"minecraft:copy_nbt\",\"source\":\"this\",\"ops\":[]}"));
        assertTrue(out.contains("minecraft:copy_custom_data"), out);
        assertEquals(-1, out.indexOf("minecraft:copy_nbt"));
    }

    @Test
    void otherRemovedVanillaProgramsAreRestored() {
        for (String p : List.of("position_color_normal", "position_tex_color_normal", "position_tex_lightmap_color", "rendertype_armor_glint",
                "rendertype_glint_direct", "rendertype_translucent_no_crumbling")) {
            var outs = LegacyShaderConverter.restoreRemovedVanillaPrograms("m", "assets/m/shaders/core/a.json",
                    ("{\"vertex\":\"" + p + "\",\"fragment\":\"minecraft:" + p + "\"}").getBytes(StandardCharsets.UTF_8));
            assertEquals(3, outs.size(), p);
            assertTrue(new String(outs.get(0).data(), StandardCharsets.UTF_8).contains("m:" + p));
        }
    }
}
