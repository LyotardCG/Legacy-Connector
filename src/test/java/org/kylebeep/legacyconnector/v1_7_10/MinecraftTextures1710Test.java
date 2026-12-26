package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The textures a mod's archive or folder adds to the {@code minecraft} domain; 1.5.2 read them from {@code textures/} at the archive's root. */
class MinecraftTextures1710Test {
    private static final String[] FILES = {"textures/blocks/goldOre2.png", "textures/items/boots.png", "textures/items/boots.txt", "textures/gui/x.png",
            "assets/minecraft/textures/blocks/a/b.png", "assets/mod/textures/blocks/c.png"};

    @TempDir
    Path dir;

    private static Set<String> found(Path source, boolean root) throws IOException {
        Set<String> out = new TreeSet<>();
        Assets1710.minecraftTextures(source, root, out);
        return out;
    }

    private void check(Path source) throws IOException {
        assertEquals(Set.of("blocks/a/b", "blocks/goldore2", "items/boots"), found(source, true));
        assertEquals(Set.of("blocks/a/b"), found(source, false), "only 1.5.2 read the root folder");
    }

    @Test
    void archive() throws IOException {
        Path zip = dir.resolve("mod.zip");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip))) {
            for (String f : FILES) out.putNextEntry(new ZipEntry(f));
        }
        check(zip);
    }

    @Test
    void unpackedFolder() throws IOException {
        for (String f : FILES) {
            Path file = dir.resolve("mod").resolve(f);
            Files.createDirectories(file.getParent());
            Files.write(file, new byte[0]);
        }
        check(dir.resolve("mod"));
    }

    @Test
    void assetPathOfASprite() {
        assertEquals("assets/minecraft/textures/blocks/goldore2.png", Assets1710.assetPath("minecraft:blocks/goldore2"));
    }

    @Test
    void namesOnly152Had() {
        assertEquals("minecraft:block/red_wool", Assets1710.texture("cloth_14", true));
        assertEquals("minecraft:item/bow_pulling_0", Assets1710.texture("bow_pull_0", false));
        assertEquals("minecraft:item/fishing_rod_cast", Assets1710.texture("fishingRod_empty", false));
        assertEquals(Assets1710.texture("planks_oak", true), Assets1710.texture("wood", true));
        assertEquals("othermod:blocks/wood", Assets1710.texture("othermod:wood", true));
    }

    static class Crop extends legacyconnector.v1_7_10.net.minecraft.block.BlockCarrot {}

    static class Plain extends legacyconnector.v1_7_10.net.minecraft.block.BlockMushroom {}

    @Test
    void classesWithFixedTexturesIn152() {
        assertEquals("carrots", Assets1710.classTexture152(Crop.class), "the nearest vanilla class counts, not its parent BlockCrops");
        assertEquals(null, Assets1710.classTexture152(Plain.class));
    }
}
