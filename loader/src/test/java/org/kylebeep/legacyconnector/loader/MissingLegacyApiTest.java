package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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

    /** A jar of {@code all} classes, of which {@code users} extend a class of a library the layer only stubs. */
    private LegacyJar jar(String id, String dependencies, int users, int all) throws IOException {
        Path file = dir.resolve(id + ".jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
            for (int i = 0; i < all; i++) {
                ClassWriter w = new ClassWriter(0);
                w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "some/" + id + "/C" + i, null, i < users ? "codechicken/lib/packet/PacketCustom" : "java/lang/Object", null);
                zip.putNextEntry(new ZipEntry("some/" + id + "/C" + i + ".class"));
                zip.write(w.toByteArray());
                zip.closeEntry();
            }
        }
        LegacyJar jar = new LegacyJar(file);
        jar.version = LegacyVersion.V1_12_2;
        LegacyModDecl mod = new LegacyModDecl();
        mod.legacyId = id;
        mod.name = id;
        mod.dependencies = dependencies;
        jar.mods.add(mod);
        return jar;
    }

    @Test
    void namesTheLibraryAModIsBuiltOnWithoutDeclaringIt() throws IOException {
        var checked = List.of(jar("built", "", 4, 20), jar("integration", "", 1, 100), jar("declares", "required-after:codechickenlib@[3,)", 10, 20));
        var problems = MissingLegacyApi.undeclared(checked, Set.of());
        assertEquals(1, problems.size());
        assertEquals("built", problems.get(0).mod().legacyId);
        assertTrue(problems.get(0).message().contains("4 of its 20 classes") && problems.get(0).message().contains("mods/1.12.2/"), problems.get(0).message());
        assertFalse(problems.get(0).fatal());
        assertTrue(MissingLegacyApi.undeclared(checked, Set.of("codechickenlib")).isEmpty());
    }
}
