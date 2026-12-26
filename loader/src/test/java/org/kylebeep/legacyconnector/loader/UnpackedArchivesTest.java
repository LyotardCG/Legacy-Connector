package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** Everything the locator unpacks from an archive lands in the unpack folder, and the layouts of real old jars are found there. */
class UnpackedArchivesTest {
    private static final String[] BAD = {"../x.jar", "..\\x.jar", "../../x.jar", "C:\\x.jar", "sub/../../x.jar", "NUL.jar"};

    @TempDir
    Path root;
    private Path nested;

    @BeforeEach
    void folders() {
        nested = root.resolve("game").resolve("nested");
    }

    private static byte[] zip(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            for (var e : files.entrySet()) {
                out.putNextEntry(new ZipEntry(e.getKey()));
                out.write(e.getValue());
                out.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    private static byte[] mod(String cls) throws IOException {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, cls, null, "net/minecraft/src/BaseMod", null);
        cw.visitEnd();
        Map<String, byte[]> f = new LinkedHashMap<>();
        f.put("mcmod.info", ("[{\"modid\":\"" + cls + "\",\"name\":\"" + cls + "\",\"version\":\"1\",\"mcversion\":\"1.4.7\"}]").getBytes(StandardCharsets.UTF_8));
        f.put(cls + ".class", cw.toByteArray());
        return zip(f);
    }

    private static byte[] manifest(String deps) {
        // a manifest line holds 72 bytes at most
        StringBuilder sb = new StringBuilder("Manifest-Version: 1.0\r\n");
        String line = "ContainedDeps: " + deps;
        for (int at = 0; at < line.length(); at += 60) sb.append(at == 0 ? "" : " ").append(line, at, Math.min(line.length(), at + 60)).append("\r\n");
        return sb.append("\r\n").toString().getBytes(StandardCharsets.UTF_8);
    }

    private Path write(String name, Map<String, byte[]> files) throws IOException {
        Path dir = Files.createDirectories(root.resolve("game").resolve("mods"));
        return Files.write(dir.resolve(name), zip(files));
    }

    /** All files below the test folder but the archives put into mods/. */
    private Set<String> unpacked() throws IOException {
        try (Stream<Path> walk = Files.walk(root)) {
            Set<String> out = new HashSet<>();
            walk.filter(Files::isRegularFile).filter(p -> !p.startsWith(root.resolve("game").resolve("mods")))
                    .forEach(p -> out.add(root.relativize(p).toString().replace('\\', '/')));
            return out;
        }
    }

    // ---------------------------------------------------------------- ContainedDeps

    @Test
    void containedLibrariesOfRealLayoutsAreFound() throws IOException {
        Map<String, byte[]> f = new LinkedHashMap<>();
        // EnderCore: the plain name, stored under META-INF/libraries; llibrary: the plain name at the root; Immersive Engineering: the name with its folder
        f.put("META-INF/MANIFEST.MF", manifest("EnderCore-0.5.78-core.jar llibrary-core-1.0.11.jar META-INF/libraries/ImmersiveEngineering-0.12-98-core.jar"));
        f.put("META-INF/libraries/EnderCore-0.5.78-core.jar", mod("mod_Ender"));
        f.put("llibrary-core-1.0.11.jar", mod("mod_LL"));
        f.put("META-INF/libraries/ImmersiveEngineering-0.12-98-core.jar", mod("mod_IE"));
        List<LegacyJar> legacy = new ArrayList<>();
        LegacyModLocator.addContainedDeps(write("Outer.jar", f), nested, legacy, new HashSet<>());
        assertEquals(List.of("EnderCore-0.5.78-core.jar", "llibrary-core-1.0.11.jar", "ImmersiveEngineering-0.12-98-core.jar"),
                legacy.stream().map(LegacyJar::fileName).toList());
        assertEquals(Set.of("game/nested/EnderCore-0.5.78-core.jar", "game/nested/llibrary-core-1.0.11.jar", "game/nested/ImmersiveEngineering-0.12-98-core.jar"), unpacked());
        assertArrayEquals(f.get("llibrary-core-1.0.11.jar"), Files.readAllBytes(nested.resolve("llibrary-core-1.0.11.jar")));
    }

    @Test
    void aLibraryAlsoInstalledInModsIsNotUnpackedAgain() throws IOException {
        Map<String, byte[]> f = new LinkedHashMap<>();
        f.put("META-INF/MANIFEST.MF", manifest("ChickenASM-1.12-1.0.2.7.jar"));
        f.put("ChickenASM-1.12-1.0.2.7.jar", mod("mod_Asm"));
        List<LegacyJar> legacy = new ArrayList<>();
        LegacyModLocator.addContainedDeps(write("ForgeMultipart.jar", f), nested, legacy, new HashSet<>(Set.of("chickenasm-1.12-1.0.2.7.jar")));
        assertTrue(legacy.isEmpty());
        assertEquals(Set.of(), unpacked());
    }

    @Test
    void containedLibraryNamesOutsideTheFolderAreRefusedAndTheRestIsUnpacked() throws IOException {
        for (String bad : BAD) {
            Map<String, byte[]> f = new LinkedHashMap<>();
            f.put("META-INF/MANIFEST.MF", manifest(bad + " good.jar"));
            f.put(bad, mod("mod_Bad"));
            f.put("META-INF/libraries/" + bad, mod("mod_Bad"));
            f.put("good.jar", mod("mod_Good"));
            List<LegacyJar> legacy = new ArrayList<>();
            LegacyModLocator.addContainedDeps(write("Outer.jar", f), nested, legacy, new HashSet<>());
            assertEquals(Set.of("game/nested/good.jar"), unpacked(), bad);
            assertEquals(1, legacy.size(), bad);
        }
    }

    @Test
    void anAbsoluteLibraryNameIsStoredUnderItsPlainName() throws IOException {
        Map<String, byte[]> f = new LinkedHashMap<>();
        f.put("META-INF/MANIFEST.MF", manifest("/x.jar"));
        f.put("/x.jar", mod("mod_X"));
        LegacyModLocator.addContainedDeps(write("Outer.jar", f), nested, new ArrayList<>(), new HashSet<>());
        assertEquals(Set.of("game/nested/x.jar"), unpacked());
    }

    @Test
    void aFileThatIsNoArchiveIsNotUnpackedAsALibrary() throws IOException {
        Map<String, byte[]> f = new LinkedHashMap<>();
        f.put("META-INF/MANIFEST.MF", manifest("run.bat"));
        f.put("run.bat", new byte[] {1});
        LegacyModLocator.addContainedDeps(write("Outer.jar", f), nested, new ArrayList<>(), new HashSet<>());
        assertEquals(Set.of(), unpacked());
    }

    // ---------------------------------------------------------------- bundles and packaged mods

    @Test
    void bundlesUnpackPlainNamesAndRefuseTheOthers() throws IOException {
        Map<String, byte[]> f = new LinkedHashMap<>();
        f.put("Pack/mod_One.zip", mod("mod_One"));
        f.put("Pack\\mod_Two.jar", mod("mod_Two")); // some old Windows archivers wrote backslashes
        f.put("..\\..\\..\\mod_Out.jar", mod("mod_Out"));
        f.put("a\\..\\..\\..\\mod_Out2.jar", mod("mod_Out2"));
        List<Path> inner = LegacyModLocator.bundledMods(write("Bundle.zip", f), nested);
        assertEquals(List.of(nested.resolve("Bundle-mod_One.zip"), nested.resolve("Bundle-mod_Two.jar")), inner);
        assertEquals(Set.of("game/nested/Bundle-mod_One.zip", "game/nested/Bundle-mod_Two.jar"), unpacked());
    }

    @Test
    void aPackagedModIsFoundAndAnUnusableNameIsPassedOver() throws IOException {
        Map<String, byte[]> f = new LinkedHashMap<>();
        f.put("readme.txt", new byte[] {1});
        f.put("Put contents into the Mods Folder/..\\..\\..\\Out.zip", mod("mod_Out"));
        f.put("Put contents into the Mods Folder/Goblins.zip", mod("mod_Goblins"));
        assertEquals(nested.resolve("Wrapper-Goblins.zip"), LegacyModLocator.packagedMod(write("Wrapper.zip", f), nested));
        assertEquals(Set.of("game/nested/Wrapper-Goblins.zip"), unpacked());
    }

    // ---------------------------------------------------------------- a mod inside one folder

    private Map<String, byte[]> wrapped() {
        Map<String, byte[]> f = new LinkedHashMap<>();
        f.put("Some Mod/mcmod.info", "[]".getBytes(StandardCharsets.UTF_8));
        f.put("Some Mod/assets/some/lang/en_US.lang", "a=b".getBytes(StandardCharsets.UTF_8));
        return f;
    }

    @Test
    void aModInsideOneFolderIsUnwrappedWithoutTheFilesOutside() throws IOException {
        Map<String, byte[]> f = wrapped();
        f.put("Some Mod/../../../out.txt", new byte[] {1});
        f.put("Some Mod/..\\..\\..\\out2.txt", new byte[] {1});
        Path[] made = LegacyModLocator.unwrapRootFolder(write("Some.zip", f), nested);
        assertNotNull(made);
        assertEquals("a=b", Files.readString(made[1].resolve("assets/some/lang/en_US.lang")));
        assertEquals(Set.of("game/nested/Some-unwrapped.jar", "game/nested/Some-unwrapped.stamp", "game/nested/Some-dir/mcmod.info",
                "game/nested/Some-dir/assets/some/lang/en_US.lang"), unpacked());
        try (var zip = new java.util.zip.ZipFile(made[0].toFile())) {
            assertEquals(List.of("mcmod.info", "assets/some/lang/en_US.lang"), zip.stream().map(ZipEntry::getName).toList());
        }
    }

    @Test
    void anArchiveThatUnpacksTooLargeIsNotUnwrapped() throws IOException {
        Map<String, byte[]> f = wrapped();
        f.put("Some Mod/big.bin", new byte[300_000]);
        Path archive = write("Some.zip", f);
        assertTrue(Files.size(archive) < 100_000, "the archive itself is small");
        assertNull(LegacyModLocator.unwrapRootFolder(archive, nested, new ArchiveBudget(100_000, 1_000_000)));
        assertFalse(Files.exists(nested.resolve("Some-unwrapped.jar")));
        assertNotNull(LegacyModLocator.unwrapRootFolder(archive, nested, new ArchiveBudget(400_000, 1_000_000)));
    }

    // ---------------------------------------------------------------- limits

    @Test
    void limitsCountTheBytesThatAreRead() throws IOException {
        Files.createDirectories(nested);
        ArchiveBudget budget = new ArchiveBudget(100, 250);
        Path target = nested.resolve("a.jar");
        budget.copyTo(new ByteArrayInputStream(new byte[100]), target);
        budget.copyTo(new ByteArrayInputStream(new byte[100]), target);
        assertThrows(ArchiveBudget.LimitException.class, () -> budget.copyTo(new ByteArrayInputStream(new byte[60]), target), "archive total");
        assertThrows(ArchiveBudget.LimitException.class, () -> new ArchiveBudget(100, 250).copyTo(new ByteArrayInputStream(new byte[101]), target), "one entry");
        assertEquals(100, Files.size(target), "the earlier file stays");
        assertEquals(Set.of("game/nested/a.jar"), unpacked(), "no temporary file is left");
    }

    @Test
    void entriesReadIntoMemoryCountToo() throws IOException {
        ArchiveBudget budget = new ArchiveBudget(100, 250);
        assertEquals(100, budget.read(new ByteArrayInputStream(new byte[100])).length);
        assertEquals(100, budget.read(new ByteArrayInputStream(new byte[100])).length);
        assertEquals(50, budget.read(new ByteArrayInputStream(new byte[50])).length, "exactly what is left");
        assertEquals(0, budget.read(new ByteArrayInputStream(new byte[0])).length);
        assertThrows(ArchiveBudget.LimitException.class, () -> budget.read(new ByteArrayInputStream(new byte[1])), "archive total");
        assertThrows(ArchiveBudget.LimitException.class, () -> budget.read(new ByteArrayInputStream(new byte[1])), "and it stays used up");
        assertThrows(ArchiveBudget.LimitException.class, () -> new ArchiveBudget(100, 250).read(new ByteArrayInputStream(new byte[101])), "one entry");
    }

    @Test
    void theLimitsLeaveRoomForTheLargestRealMods() {
        assertTrue(ArchiveBudget.MAX_ENTRY >= 2L * 385_736_381L, "Pixelmon 1.12.2 8.4.3");
        assertTrue(ArchiveBudget.MAX_ARCHIVE >= ArchiveBudget.MAX_ENTRY);
    }
}
