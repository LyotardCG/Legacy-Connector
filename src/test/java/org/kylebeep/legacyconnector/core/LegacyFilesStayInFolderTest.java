package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The legacy API's own file lookups (map data, structure templates) in both shims stay below their folder. */
class LegacyFilesStayInFolderTest {
    private static void inFolder(File folder, File file) {
        assertTrue(file.toPath().toAbsolutePath().normalize().startsWith(folder.toPath().toAbsolutePath().normalize()), file.toString());
    }

    @Test
    void mapData1710(@TempDir Path dir) {
        var saves = new legacyconnector.v1_7_10.net.minecraft.world.storage.SaveHandler(dir.resolve("world").toFile(), "world");
        File data = dir.resolve("world").resolve("data").toFile();
        assertEquals(new File(data, "village.dat"), saves.getMapFileFromName("village"));
        for (String n : new String[] {"../level", "..\\..\\options", "/etc/x"}) inFolder(data, saves.getMapFileFromName(n));
    }

    @Test
    void mapData1122(@TempDir Path dir) {
        var saves = new legacyconnector.v1_12_2.net.minecraft.world.storage.SaveHandler(dir.toFile(), "world", true, null);
        File data = saves.getMapFileFromName("village").getParentFile();
        assertEquals("village.dat", saves.getMapFileFromName("village").getName());
        for (String n : new String[] {"../level", "..\\..\\options", "/etc/x"}) inFolder(data, saves.getMapFileFromName(n));
    }

    @Test
    void structureTemplates1122(@TempDir Path dir) throws Exception {
        Path folder = Files.createDirectories(dir.resolve("structures"));
        Files.write(dir.resolve("outside.nbt"), new byte[] {1, 2, 3});
        var manager = new legacyconnector.v1_12_2.net.minecraft.world.gen.structure.template.TemplateManager(folder.toString(), null);
        for (String n : new String[] {"../outside", "a/../../outside"}) {
            var id = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("mod", n);
            manager.getTemplate(null, id);
            assertFalse(manager.writeTemplate(null, id), n);
        }
        assertEquals(3, Files.size(dir.resolve("outside.nbt")));
        var house = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("mod", "village/house");
        manager.getTemplate(null, house);
        assertTrue(manager.writeTemplate(null, house));
        assertTrue(Files.isRegularFile(folder.resolve("village/house.nbt")));
    }
}
