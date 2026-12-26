package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.model.ModelBase;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.SetVisibility;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.VisGraph;
import legacyconnector.v1_12_2.net.minecraft.client.resources.FolderResourcePack;
import legacyconnector.v1_12_2.net.minecraft.client.resources.ResourceIndex;
import legacyconnector.v1_12_2.net.minecraft.client.resources.ResourceIndexFolder;
import legacyconnector.v1_12_2.net.minecraft.client.resources.data.LanguageMetadataSectionSerializer;
import legacyconnector.v1_12_2.net.minecraft.client.util.SearchTree;
import legacyconnector.v1_12_2.net.minecraft.client.util.SuffixArray;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;

/** Members of 1.12.2's client that work without a running game. */
class ClientMembers1122Test {
    @TempDir
    Path folder;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** The HUD's parts are the modern HUD's private methods, found by name: a renamed one would leave the part out silently. */
    @Test
    void everyHudPartIsThere() {
        Object[][] parts = {{"renderCrosshair", 2}, {"renderEffects", 2}, {"renderItemHotbar", 2}, {"renderJumpMeter", 3}, {"renderExperienceBar", 2},
            {"renderExperienceLevel", 2}, {"renderSelectedItemName", 2}, {"renderDemoOverlay", 2}, {"renderPlayerHealth", 1}, {"renderTextureOverlay", 3},
            {"renderVignette", 2}, {"renderPortalOverlay", 2}, {"renderVehicleHealth", 1}};
        for (Object[] part : parts) assertTrue(Hud1122.find((String) part[0], (int) part[1]).isPresent(), (String) part[0]);
    }

    @Test
    void packNamesAreFileNames() {
        List<String> ids = new ArrayList<>(List.of("vanilla", "file/Old Pack.zip"));
        var names = new PackNames1122(ids);
        assertEquals(List.of("vanilla", "Old Pack.zip"), names);
        assertTrue(names.remove("Old Pack.zip"));
        assertEquals(List.of("vanilla"), ids);
        names.clear();
        assertTrue(ids.isEmpty());
    }

    @Test
    void searchFindsPartsOfNames() {
        var index = new SuffixArray<String>();
        for (String s : new String[] {"stone", "sandstone", "stone brick", "oak"}) index.add(s, s);
        index.generate();
        assertEquals(List.of("stone", "sandstone", "stone brick"), index.search("stone"));
        assertEquals(List.of("sandstone"), index.search("dst"));
        assertEquals(List.of(), index.search("stones"));
        assertEquals(List.of("oak"), index.search("k").stream().filter(s -> !s.contains("b")).toList());

        var tree = new SearchTree<String>(s -> List.of(s), s -> List.of(new ResourceLocation("mod", s.replace(' ', '_'))));
        tree.add("Stone Brick");
        tree.add("Oak");
        tree.recalculate();
        assertEquals(List.of("Stone Brick"), tree.search("brick"));
        assertEquals(List.of("Oak"), tree.search("mod:oak"));
        assertEquals(List.of("Stone Brick", "Oak"), tree.search("mod:"));
    }

    @Test
    void aWallClosesTheSectionOff() {
        var graph = new VisGraph();
        for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) graph.setOpaqueCube(new BlockPos(100 * 16 + 8, y, z));
        SetVisibility seen = graph.computeVisibility();
        assertFalse(seen.isVisible(EnumFacing.WEST, EnumFacing.EAST));
        assertTrue(seen.isVisible(EnumFacing.WEST, EnumFacing.UP));
        assertTrue(seen.isVisible(EnumFacing.UP, EnumFacing.EAST));

        var half = new VisGraph();
        for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) half.setOpaqueCube(new BlockPos(8, y, z));
        assertEquals(EnumSet.complementOf(EnumSet.of(EnumFacing.EAST)), half.getVisibleFacings(new BlockPos(0, 0, 0)));

        var few = new VisGraph();
        few.setOpaqueCube(new BlockPos(0, 0, 0));
        assertTrue(few.computeVisibility().isVisible(EnumFacing.WEST, EnumFacing.EAST));

        var table = new SetVisibility();
        table.setVisible(EnumFacing.DOWN, EnumFacing.EAST, true);
        assertEquals("  D U N S W E\nD   n n n n Y\nU n   n n n n\nN n n   n n n\nS n n n   n n\nW n n n n   n\nE Y n n n n  \n", table.toString());
    }

    @Test
    void languagesOfAPack() {
        var reader = new LanguageMetadataSectionSerializer();
        var section = reader.deserialize(JsonParser.parseString("{\"xx_yy\":{\"region\":\"Y\",\"name\":\"X\",\"bidirectional\":true}}"), null, null);
        assertEquals(1, section.getLanguages().size());
        assertTrue(section.getLanguages().iterator().next().isBidirectional());
        assertThrows(JsonParseException.class, () -> reader.deserialize(JsonParser.parseString("{\"xx\":{\"region\":\"\",\"name\":\"X\"}}"), null, null));
    }

    private static final class Pack extends FolderResourcePack {
        Pack(File folder) {
            super(folder);
        }

        File file(String name) {
            return getFile(name);
        }

        @Override
        public boolean hasResourceName(String name) {
            return super.hasResourceName(name);
        }

        @Override
        public java.io.InputStream getInputStreamByName(String name) throws java.io.IOException {
            return super.getInputStreamByName(name);
        }

        static boolean valid(File file, String name) throws java.io.IOException {
            return validatePath(file, name);
        }
    }

    @Test
    void aPacksFileByItsExactName() throws Exception {
        Path pack = Files.createDirectories(folder.resolve("pack/assets/mod"));
        Files.writeString(pack.resolve("a.txt"), "a");
        Files.writeString(folder.resolve("outside.txt"), "o");
        var read = new Pack(folder.resolve("pack").toFile());
        assertNotNull(read.file("assets/mod/a.txt"));
        assertNull(read.file("assets/mod/A.txt")); // Windows would find it
        assertTrue(read.resourceExists(new ResourceLocation("mod", "a.txt")));
        assertFalse(read.hasResourceName("assets/MOD/a.txt"));
        assertThrows(java.io.FileNotFoundException.class, () -> read.getInputStreamByName("assets/mod/A.txt"));
        assertNull(read.file("../outside.txt"));
        assertTrue(Pack.valid(pack.resolve("a.txt").toFile(), "assets/mod/a.txt"));
        assertEquals(java.util.Set.of("mod"), read.getResourceDomains());
    }

    @Test
    void assetIndexNamesFiles() throws Exception {
        Files.createDirectories(folder.resolve("indexes"));
        Files.writeString(folder.resolve("indexes/1.12.json"),
                "{\"objects\":{\"minecraft/lang/x.lang\":{\"hash\":\"abcd\"},\"pack.mcmeta\":{\"hash\":\"ef01\"}}}");
        var index = new ResourceIndex(folder.toFile(), "1.12");
        var name = new ResourceLocation("lang/x.lang");
        assertEquals(folder.resolve("objects/ab/abcd").toFile(), index.getFile(name));
        assertFalse(index.isFileExisting(name));
        Files.createDirectories(folder.resolve("objects/ab"));
        Files.writeString(folder.resolve("objects/ab/abcd"), "");
        assertTrue(index.isFileExisting(name));
        assertEquals(folder.resolve("objects/ef/ef01").toFile(), index.getPackMcmeta());
        assertNull(new ResourceIndex(folder.toFile(), "missing").getFile(name));
        Files.writeString(folder.resolve("indexes/broken.json"), "{\"objects\":{\"minecraft/lang/x.lang\":{\"size\":1}}}");
        assertNull(new ResourceIndex(folder.toFile(), "broken").getFile(name)); // logged, not thrown
        assertEquals(new File(folder.toFile(), "minecraft/lang/x.lang"), new ResourceIndexFolder(folder.toFile()).getFile(name));
    }

    /** The models mods build on are made without a running game (mods make them while they load). */
    @Test
    void modelsAreBuilt() {
        ModelBase[] models = {new legacyconnector.v1_12_2.net.minecraft.client.model.ModelDragon(0.0F),
            new legacyconnector.v1_12_2.net.minecraft.client.model.ModelDragonHead(0.0F), new legacyconnector.v1_12_2.net.minecraft.client.model.ModelGuardian(),
            new legacyconnector.v1_12_2.net.minecraft.client.model.ModelMagmaCube(), new legacyconnector.v1_12_2.net.minecraft.client.model.ModelVex(),
            new legacyconnector.v1_12_2.net.minecraft.client.model.ModelEvokerFangs(), new legacyconnector.v1_12_2.net.minecraft.client.model.ModelShulkerBullet(),
            new legacyconnector.v1_12_2.net.minecraft.client.model.ModelArmorStandArmor()};
        for (ModelBase model : models) {
            assertFalse(model.boxList.isEmpty(), model.getClass().getSimpleName());
            for (var part : model.boxList) assertTrue(!part.cubeList.isEmpty() || part.childModels != null || model.getClass().getSimpleName().startsWith("ModelArmorStand"));
        }
    }
}
