package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** The classes an add-on needs of a mod, recognized by the mod's id in their package. */
class MissingLegacyApiTest {
    @TempDir Path dir;

    @Test
    void findsTheClassesOfTheRequiredMod() throws IOException {
        Path jar = dir.resolve("addon.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            for (String[] c : new String[][] {{"com/x/addon/Tile", "com/x/basemodlegacy/tile/Stove"}, {"com/x/basemod/Own", "java/lang/Object"}, {"com/x/addon/Uses", "com/x/basemod/Own"}}) {
                ClassWriter w = new ClassWriter(0);
                w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, c[0], null, c[1], null);
                zip.putNextEntry(new ZipEntry(c[0] + ".class"));
                zip.write(w.toByteArray());
                zip.closeEntry();
            }
        }
        assertEquals(Set.of("com/x/basemodlegacy/tile/Stove"), MissingLegacyApi.named(jar, "BaseMod"));
        assertTrue(MissingLegacyApi.named(jar, "othermod").isEmpty());
    }
}
