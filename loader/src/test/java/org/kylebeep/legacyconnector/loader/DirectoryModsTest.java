package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** Mods that lie in mods/ as folders: a folder that is a mod's root, and a mod's inner folders put there side by side. */
class DirectoryModsTest {
    private static void write(Path file, byte[] content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.write(file, content);
    }

    private static byte[] type(String name) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void aFolderThatIsTheModsRootStaysOneMod(@TempDir Path temp) throws IOException {
        Path mods = temp.resolve("mods");
        write(mods.resolve("heli/net/heli/Main.class"), type("net/heli/Main"));
        write(mods.resolve("heli/assets/heli/a.png"), new byte[1]);
        List<DirectoryMods.Packed> packed = DirectoryMods.pack(mods, temp.resolve("out"));
        assertEquals(1, packed.size());
        assertEquals(mods.resolve("heli"), packed.get(0).folder());
        try (ZipFile zip = new ZipFile(packed.get(0).jar().toFile())) {
            assertNotNull(zip.getEntry("net/heli/Main.class"));
        }
    }

    @Test
    void innerFoldersOfOneModArePackedTogether(@TempDir Path temp) throws IOException {
        Path mods = temp.resolve("mods");
        write(mods.resolve("resin/Main.class"), type("resin/Main"));
        write(mods.resolve("resin/blocks/Tap.class"), type("resin/blocks/Tap"));
        write(mods.resolve("textures/items/tap.png"), new byte[1]);
        write(mods.resolve("mcmod.info"), "[]".getBytes());
        write(mods.resolve("another.zip"), new byte[1]);
        write(mods.resolve("minimap/waypoints.txt"), new byte[1]);
        write(mods.resolve("1.6.4/notes.txt"), new byte[1]);
        List<DirectoryMods.Packed> packed = DirectoryMods.pack(mods, temp.resolve("out"));
        assertEquals(1, packed.size());
        assertNull(packed.get(0).folder());
        assertEquals(List.of("resin/", "textures/", "mcmod.info"), packed.get(0).unpacked());
        try (ZipFile zip = new ZipFile(packed.get(0).jar().toFile())) {
            assertEquals(List.of("mcmod.info", "resin/Main.class", "resin/blocks/Tap.class", "textures/items/tap.png"),
                    zip.stream().map(e -> e.getName()).toList());
        }
        assertTrue(Files.exists(mods.resolve("resin/Main.class")), "the user's files stay");
        assertTrue(DirectoryMods.unpackedText(packed.get(0)).contains("resin/, textures/, mcmod.info"));
    }
}
