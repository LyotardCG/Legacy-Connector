package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.transform.ForwardStage;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Recognition of Forge 1.13.2 jars ({@link Mc1132Jars}): source version 1.13.2, hosted as 1.20.1 after forward stage Y0 and the stages after it. */
class Mc1132JarsTest {
    private static final String PLAYER_113 = "net/minecraft/entity/player/EntityPlayer", PLAYER_114 = "net/minecraft/entity/player/PlayerEntity";
    @TempDir
    Path dir;

    @AfterEach
    void clearSwitch() {
        System.clearProperty(LoaderFlags.MC1132.property());
    }

    private LegacyVersion source(String file, String forge, String mc, String... classRefs) throws IOException {
        StringBuilder toml = new StringBuilder("modLoader=\"javafml\"\nloaderVersion=\"[25,)\"\n[[mods]]\nmodId=\"examplemod\"\nversion=\"1.0\"\n");
        if (forge != null) toml.append("[[dependencies.examplemod]]\nmodId=\"forge\"\nmandatory=true\nversionRange=\"").append(forge).append("\"\n");
        if (mc != null) toml.append("[[dependencies.examplemod]]\nmodId=\"minecraft\"\nmandatory=true\nversionRange=\"").append(mc).append("\"\n");
        Path p = dir.resolve(file);
        Files.createDirectories(p.getParent());
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
            out.putNextEntry(new ZipEntry("META-INF/mods.toml"));
            out.write(toml.toString().getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
            for (int i = 0; i < Math.max(1, classRefs.length); i++) {
                out.putNextEntry(new ZipEntry("example/C" + i + ".class"));
                out.write(using("example/C" + i, classRefs.length == 0 ? "net/minecraft/item/Item" : classRefs[i]));
                out.closeEntry();
            }
        }
        try (ZipFile zip = new ZipFile(p.toFile())) {
            LegacyJar j = LegacyJarInspector.inspectForge1201(zip, p);
            assertNotNull(j, file);
            assertEquals(LegacyVersion.V1_20_1, j.version);
            return j.sourceVersion;
        }
    }

    private static byte[] using(String name, String ref) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_STATIC, "make", "()Ljava/lang/Object;", null, null);
        mv.visitCode();
        mv.visitTypeInsn(Opcodes.NEW, ref);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(1, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    @Test
    void aRangeOf113Only() throws IOException {
        for (String range : new String[] {"[1.13.2]", "[1.13,1.14)", "[1.13.2,1.14)", "1.13.2"}) assertEquals(LegacyVersion.V1_13_2, source("a.jar", "[25,)", range), range);
        assertEquals("1.13.2", ForwardStage.chainFrom("1.13.2").get(0).source());
        assertEquals("1.14.4", ForwardStage.chainFrom("1.13.2").get(1).source());
    }

    @Test
    void classesDecideAnOpenRange() throws IOException {
        assertEquals(LegacyVersion.V1_13_2, source("b.jar", "[25,)", "[1.13.2,)", PLAYER_113));
        assertEquals(LegacyVersion.V1_13_2, source("c.jar", "[25,)", null, PLAYER_113));
        assertEquals(LegacyVersion.V1_13_2, source("d.jar", null, null, "net/minecraftforge/fml/common/gameevent/TickEvent"));
        assertNotEquals(LegacyVersion.V1_13_2, source("e.jar", "[25,)", "[1.13.2,)"), "no class says 1.13");
    }

    @Test
    void theFolderDecidesWhenNothingSpeaksAgainstIt() throws IOException {
        assertEquals(LegacyVersion.V1_13_2, source("mods/1.13.2/f.jar", "[25,)", null));
        assertNotEquals(LegacyVersion.V1_13_2, source("mods/1.13.2/g.jar", "[28,)", null));
        assertNotEquals(LegacyVersion.V1_13_2, source("mods/1.13.2/h.jar", null, "[1.14.4]"));
    }

    @Test
    void neighboursStay() throws IOException {
        assertEquals(LegacyVersion.V1_14_4, source("i.jar", "[28,)", "[1.14.4]", PLAYER_114));
        assertEquals(LegacyVersion.V1_14_4, source("j.jar", "[25,)", "[1.14.4]", PLAYER_113), "the range names 1.14 only");
        assertNotEquals(LegacyVersion.V1_13_2, source("k.jar", "[25,)", "[1.13.2,1.14.4]", PLAYER_113, PLAYER_114), "code for both versions");
        assertNotEquals(LegacyVersion.V1_13_2, source("l.jar", "[25,)", "[1.13.2]", PLAYER_114), "a stale range over 1.14 classes");
        assertNotEquals(LegacyVersion.V1_13_2, source("m.jar", "[31,)", "[1.15.2]", PLAYER_114));
        assertNotEquals(LegacyVersion.V1_13_2, source("n.jar", "[47,)", null, "net/minecraft/world/entity/player/Player"));
    }

    @Test
    void theSwitchHandsThemBack() throws IOException {
        System.setProperty(LoaderFlags.MC1132.property(), "false");
        assertNotEquals(LegacyVersion.V1_13_2, source("o.jar", "[25,)", "[1.13.2]", PLAYER_113));
    }
}
