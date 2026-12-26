package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/**
 * A variant of a blockstate file an item registered ("mod:upgrade#upgrade=solar", no model file of that name) is loaded as the model written for that
 * variant. Its variant was dropped: the game was asked for models/item/upgrade.json, which no such mod has, and the mod's own lookups got that.
 */
class ItemVariantModels1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static com.google.gson.JsonObject file() {
        return com.google.gson.JsonParser.parseString("""
                {"forge_marker": 1, "defaults": {"model": "builtin/generated"}, "variants": {
                  "upgrade": {"solar": {"textures": {"layer0": "variantmod:items/solar"}}, "speed": {"textures": {"layer0": "variantmod:items/speed"}}},
                  "inventory": [{}]}}""").getAsJsonObject();
    }

    /** The blockstate file is asked before the model file, so it has to say which variants it has. */
    @Test
    void theFilesOwnVariants() {
        assertTrue(Assets1122.namesVariant(file(), "upgrade=solar"));
        assertTrue(Assets1122.namesVariant(file(), "inventory"));
        assertFalse(Assets1122.namesVariant(file(), "upgrade=other"));
        assertFalse(Assets1122.namesVariant(file(), "upgrade=solar,color=red"));
        assertFalse(Assets1122.namesVariant(file(), "normal"));
        var plain = com.google.gson.JsonParser.parseString("{\"variants\": {\"a=1,b=2\": {\"model\": \"variantmod:x\"}}}").getAsJsonObject();
        assertTrue(Assets1122.namesVariant(plain, "a=1,b=2"));
        assertFalse(Assets1122.namesVariant(plain, "a=1"));
    }

    /** An item's model per metadata: the variant when the file has it, or null, and then the model file is taken. */
    @Test
    void aModelPerMetadataComesFromTheNamedVariant() {
        var out = new java.util.HashMap<String, java.util.function.Supplier<byte[]>>();
        var solar = Assets1122.namedVariantModel(new ModelResourceLocation("variantmod:upgrade", "upgrade=solar"), out, file());
        assertEquals("variantmod:items/solar", solar.getAsJsonObject("textures").get("layer0").getAsString());
        assertNull(Assets1122.namedVariantModel(new ModelResourceLocation("variantmod:upgrade", "upgrade=other"), out, file()));
        assertNull(Assets1122.namedVariantModel(new ModelResourceLocation("variantmod:upgrade", "inventory"), out, null));
    }

    /** The item names variant "solar" of a file that is there twice, as blockstate file and as model file: it draws the variant, another one keeps the file. */
    @Test
    void theNamedVariantIsWrittenBesideTheModelFile(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        var assets = java.nio.file.Files.createDirectories(dir.resolve("assets/variantfiles"));
        java.nio.file.Files.createDirectories(assets.resolve("blockstates"));
        java.nio.file.Files.createDirectories(assets.resolve("models/item"));
        java.nio.file.Files.writeString(assets.resolve("blockstates/both.json"), file().toString());
        java.nio.file.Files.writeString(assets.resolve("models/item/both.json"), "{\"parent\": \"item/generated\"}");
        var thread = Thread.currentThread();
        var before = thread.getContextClassLoader();
        try (var loader = new java.net.URLClassLoader(new java.net.URL[] {dir.toUri().toURL()}, before)) {
            thread.setContextClassLoader(loader);
            var out = new java.util.HashMap<String, java.util.function.Supplier<byte[]>>();
            var named = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("variantfiles", "named");
            assertTrue(Assets1122.writeNamedVariant(new ModelResourceLocation("variantfiles:both", "upgrade=solar"), named, java.util.Set.of(), out));
            var model = com.google.gson.JsonParser.parseString(new String(out.get("assets/legacyconnector/models/item/legacy_variant/variantfiles/named.json").get(),
                    java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("variantmod:items/solar", model.getAsJsonObject("textures").get("layer0").getAsString());
            assertEquals("legacyconnector:item/legacy_variant/variantfiles/named", Assets1122.collidingItemModels().get(named).toString());

            var other = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("variantfiles", "other");
            assertFalse(Assets1122.writeNamedVariant(new ModelResourceLocation("variantfiles:both", "upgrade=other"), other, java.util.Set.of(), out));
            assertNull(Assets1122.collidingItemModels().get(other));
        } finally {
            thread.setContextClassLoader(before);
        }
    }

    @Test
    void aBlockstateVariantIsItsOwnModel() {
        var solar = new ModelResourceLocation("variantmod:upgrade", "upgrade=solar");
        var plain = new ResourceLocation("variantmod", "clip");
        ModelLoader.registerItemVariants(new Item(), solar, plain);
        assertEquals("variantmod:item/upgrade", ModelLoader.mcc$allItemVariantModels().get(solar.toString()).toString(), "nothing written: the file");

        var out = new java.util.HashMap<String, java.util.function.Supplier<byte[]>>();
        assertEquals("variantmod:item/lc1122/mesh/upgrade_upgrade_solar", Assets1122.variantItemModel(solar, out, file()));
        assertTrue(out.containsKey("assets/variantmod/models/item/lc1122/mesh/upgrade_upgrade_solar.json"));
        var written = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("variantmod", "item/lc1122/mesh/upgrade_upgrade_solar");
        var models = ModelLoader.mcc$allItemVariantModels();
        assertEquals(written, models.get(solar.toString()));
        assertEquals("variantmod:item/clip", models.get(plain.toString()).toString());
    }
}
