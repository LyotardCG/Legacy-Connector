package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.module.Configuration;
import java.lang.module.ModuleFinder;
import java.lang.module.ResolutionException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SplitPackageResolverTest {
    private static Path jar(Path dir, String name, String... entries) throws IOException {
        Path p = dir.resolve(name);
        try (OutputStream o = Files.newOutputStream(p); ZipOutputStream z = new ZipOutputStream(o)) {
            for (String e : entries) {
                z.putNextEntry(new ZipEntry(e));
                z.write(new byte[] {1});
                z.closeEntry();
            }
        }
        return p;
    }

    private static Path moduleJar(Path dir, String fileName, String moduleName, String... entries) throws IOException {
        Path path = dir.resolve(fileName);
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.getMainAttributes().putValue("Automatic-Module-Name", moduleName);
        try (OutputStream output = Files.newOutputStream(path);
                ZipOutputStream zip = new ZipOutputStream(output)) {
            zip.putNextEntry(new ZipEntry("META-INF/MANIFEST.MF"));
            manifest.write(zip);
            zip.closeEntry();
            for (String entry : entries) {
                zip.putNextEntry(new ZipEntry(entry));
                zip.write(new byte[] {1});
                zip.closeEntry();
            }
        }
        return path;
    }

    private static Configuration resolveModules(List<Path> jars) {
        ModuleFinder finder = ModuleFinder.of(jars.toArray(Path[]::new));
        Set<String> roots = new HashSet<>();
        finder.findAll().forEach(module -> roots.add(module.descriptor().name()));
        return ModuleLayer.boot().configuration().resolve(ModuleFinder.of(), finder, roots);
    }

    @Test
    void theStrippedCopyOfAClassOnlyTranslationKeepsItsIndexAndFollowsARewrite(@TempDir Path dir) throws IOException {
        Path cache = Files.createDirectories(dir.resolve("cache"));
        Path a = jar(cache, "a.jar", "shaded/lib/Util.class", "moda/ModA.class", OverlayJars.INDEX);
        Path b = jar(cache, "b.jar", "shaded/lib/Util.class", "modb/ModB.class");
        SplitPackageResolver.Outcome first = SplitPackageResolver.resolve(List.of(a, b), cache);
        Path strippedA = first.jars().get(0);
        assertFalse(strippedA.equals(a), "the shared package is taken out of a copy");
        try (ZipFile zip = new ZipFile(strippedA.toFile())) {
            assertNotNull(zip.getEntry(OverlayJars.INDEX), "the copy still names the files its original serves");
            assertNull(zip.getEntry("shaded/lib/Util.class"));
        }
        // the translation is written again under the same name (the switch turned off: whole now): a new copy, not the stale one
        Files.delete(a);
        jar(cache, "a.jar", "shaded/lib/Util.class", "moda/ModA.class", "assets/moda/textures/x.png");
        Files.setLastModifiedTime(a, java.nio.file.attribute.FileTime.fromMillis(Files.getLastModifiedTime(a).toMillis() + 5000));
        SplitPackageResolver.Outcome second = SplitPackageResolver.resolve(List.of(a, b), cache);
        assertFalse(second.jars().get(0).equals(strippedA));
        try (ZipFile zip = new ZipFile(second.jars().get(0).toFile())) {
            assertNull(zip.getEntry(OverlayJars.INDEX));
            assertNotNull(zip.getEntry("assets/moda/textures/x.png"));
        }
    }

    @Test
    void theApisAuthorKeepsItsCopyOverARicherShadedOne() {
        Path mek = Path.of("mekanism.jar");
        Path pipez = Path.of("pipez.jar");
        var sizes = java.util.Map.of(mek, java.util.Map.of("mekanism/api/recipes", 40, "mekanism/api/recipes/chemical", 6, "mekanism/common", 900),
                pipez, java.util.Map.of("mekanism/api/recipes", 45, "de/maxhenkel/pipez", 120));
        assertEquals(mek, SplitPackageResolver.apiAuthor("mekanism/api/recipes", List.of(pipez, mek), sizes));
        // no author among the copies, or a generic root: the member count decides as before
        assertNull(SplitPackageResolver.apiAuthor("mekanism/api/recipes", List.of(pipez), sizes));
        var shaded = java.util.Map.of(mek, java.util.Map.of("com/api/x", 1, "com/a", 3), pipez, java.util.Map.of("com/api/x", 1, "com/b", 3));
        assertNull(SplitPackageResolver.apiAuthor("com/api/x", List.of(pipez, mek), shaded));
        assertNull(SplitPackageResolver.apiAuthor("mekanism/apitools", List.of(pipez, mek), sizes), "only an api folder");
    }

    @Test
    void hostProvidedPackagesAreDropped() {
        assertTrue(SplitPackageResolver.droppedWith("org/openjdk/nashorn/api/scripting", Set.of()));
        assertTrue(SplitPackageResolver.droppedWith("org/openjdk/nashorn/internal/objects", Set.of()));
        assertTrue(SplitPackageResolver.droppedWith("some/lib", Set.of("some/lib")));
        assertFalse(SplitPackageResolver.droppedWith("some/lib", Set.of("other/lib")));
        assertFalse(SplitPackageResolver.droppedWith("com/example/mod", Set.of()));
    }

    @Test
    void bundledNashornIsStrippedFromTheLegacyJarAndNotShared(@TempDir Path dir) throws IOException {
        Path mod = jar(dir, "huaji.jar", "org/openjdk/nashorn/api/scripting/NashornScriptEngineFactory.class", "com/example/Mod.class");
        Path other = jar(dir, "other.jar", "com/other/Thing.class");
        Path cache = Files.createDirectory(dir.resolve("cache"));
        SplitPackageResolver.Outcome out = SplitPackageResolver.resolve(List.of(mod, other), cache);
        assertNotNull(out.sharedLibrary());
        try (ZipFile z = new ZipFile(out.jars().get(0).toFile())) {
            assertNull(z.getEntry("org/openjdk/nashorn/api/scripting/NashornScriptEngineFactory.class"));
            assertNotNull(z.getEntry("com/example/Mod.class"));
        }
        try (ZipFile z = new ZipFile(out.sharedLibrary().toFile())) {
            assertNull(z.getEntry("org/openjdk/nashorn/api/scripting/NashornScriptEngineFactory.class"));
        }
        assertEquals(other, out.jars().get(1));
    }

    @Test
    void nativeModPackageConflictIsMergedBeforeAutomaticModulesResolve(@TempDir Path dir) throws IOException {
        Path connector = moduleJar(dir, "legacyconnector.jar", "legacyconnector", "net/minecraftforge/network/NetworkDirection.class");
        Path aeroie = moduleJar(dir, "AeroIE-1.1.0.jar", "vsie",
                "net/minecraftforge/network/NetworkEvent.class", "net/minecraftforge/network/NetworkEvent$Context.class");
        Path createUltimine = moduleJar(dir, "createultimine.jar", "createultimine", "com/example/createultimine/Mod.class");
        List<Path> originalModules = List.of(connector, aeroie, createUltimine);
        assertThrows(ResolutionException.class, () -> resolveModules(originalModules));

        Set<String> overlaps = SplitPackageResolver.findConflicts(connector, List.of(aeroie, createUltimine)).packages();
        assertEquals(Set.of("net/minecraftforge/network"), overlaps);

        Path cache = Files.createDirectory(dir.resolve("cache"));
        SplitPackageResolver.Outcome outcome = SplitPackageResolver.resolve(
                originalModules, cache, Set.of(), Set.copyOf(List.of(connector, aeroie)));

        assertNotNull(outcome.sharedLibrary());
        try (ZipFile strippedConnector = new ZipFile(outcome.jars().get(0).toFile());
                ZipFile strippedAeroie = new ZipFile(outcome.jars().get(1).toFile());
                ZipFile shared = new ZipFile(outcome.sharedLibrary().toFile())) {
            assertNull(strippedConnector.getEntry("net/minecraftforge/network/NetworkDirection.class"));
            assertNull(strippedAeroie.getEntry("net/minecraftforge/network/NetworkEvent.class"));
            assertNull(strippedAeroie.getEntry("net/minecraftforge/network/NetworkEvent$Context.class"));
            assertNotNull(shared.getEntry("net/minecraftforge/network/NetworkDirection.class"));
            assertNotNull(shared.getEntry("net/minecraftforge/network/NetworkEvent.class"));
            assertNotNull(shared.getEntry("net/minecraftforge/network/NetworkEvent$Context.class"));
        }
        assertDoesNotThrow(() -> resolveModules(List.of(
                outcome.jars().get(0), outcome.jars().get(1), outcome.jars().get(2), outcome.sharedLibrary())));
    }

    @Test
    void serviceFileLosesProvidersThatMoved() {
        byte[] file = String.join(System.lineSeparator(), "# comment", "a.moved.Impl", "b.kept.Other").getBytes(java.nio.charset.StandardCharsets.UTF_8);
        String kept = new String(SplitPackageResolver.withoutProviders(file, Set.of("a/moved")), java.nio.charset.StandardCharsets.UTF_8);
        assertFalse(kept.contains("a.moved.Impl"));
        assertTrue(kept.contains("b.kept.Other"));
        assertNull(SplitPackageResolver.withoutProviders("a.moved.Impl".getBytes(java.nio.charset.StandardCharsets.UTF_8), Set.of("a/moved")));
    }

    @Test
    void packagesWithoutACommonClassStayInTheOwnersJar(@TempDir Path dir) throws IOException {
        Path big = jar(dir, "big.jar", "shadows/Main.class", "shadows/Holders.class", "shadows/ench/Module.class", "api/shared/Api.class");
        Path small = jar(dir, "small.jar", "shadows/Fix.class", "api/shared/Api.class");
        Path cache = Files.createDirectory(dir.resolve("cache"));
        SplitPackageResolver.Outcome out = SplitPackageResolver.resolve(List.of(big, small), cache);
        assertEquals(Set.of("api/shared"), out.sharedPackages());
        try (ZipFile owner = new ZipFile(out.jars().get(0).toFile()); ZipFile donor = new ZipFile(out.jars().get(1).toFile())) {
            assertNotNull(owner.getEntry("shadows/Holders.class"));
            assertNotNull(owner.getEntry("shadows/Fix.class"));
            assertNull(donor.getEntry("shadows/Fix.class"));
        }
    }
    /** A minimal generated mod entry: its own class literal in the constructor (as ModConstructors1201 writes for injectSubscribers). */
    private static byte[] entryClass(String name) {
        org.objectweb.asm.ClassWriter w = new org.objectweb.asm.ClassWriter(org.objectweb.asm.ClassWriter.COMPUTE_MAXS);
        w.visit(org.objectweb.asm.Opcodes.V17, org.objectweb.asm.Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        w.visitAnnotation("Lnet/neoforged/fml/common/Mod;", true).visitEnd();
        org.objectweb.asm.MethodVisitor m = w.visitMethod(org.objectweb.asm.Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        m.visitCode();
        m.visitVarInsn(org.objectweb.asm.Opcodes.ALOAD, 0);
        m.visitMethodInsn(org.objectweb.asm.Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        m.visitLdcInsn(org.objectweb.asm.Type.getObjectType(name));
        m.visitInsn(org.objectweb.asm.Opcodes.POP);
        m.visitInsn(org.objectweb.asm.Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static Path jarWith(Path dir, String name, java.util.Map<String, byte[]> entries) throws IOException {
        Path p = dir.resolve(name);
        try (OutputStream o = Files.newOutputStream(p); ZipOutputStream z = new ZipOutputStream(o)) {
            for (var e : entries.entrySet()) {
                z.putNextEntry(new ZipEntry(e.getKey()));
                z.write(e.getValue());
                z.closeEntry();
            }
        }
        return p;
    }

    @Test
    void modEntriesStayInTheirOwnJar(@TempDir Path dir) throws IOException {
        // two modules of one mod keep their main classes in one package (ProjectRed: mrtjp/projectred/ProjectRedCore and ProjectRedTransmission)
        java.util.Map<String, byte[]> core = new java.util.TreeMap<>();
        core.put("mrtjp/projectred/ProjectRedCore.class", new byte[] {1});
        core.put("mrtjp/projectred/ProjectRedCore_LcModEntry.class", entryClass("mrtjp/projectred/ProjectRedCore_LcModEntry"));
        core.put("mrtjp/projectred/core/Big.class", new byte[] {1});
        java.util.Map<String, byte[]> wires = new java.util.TreeMap<>();
        wires.put("mrtjp/projectred/ProjectRedTransmission.class", new byte[] {1});
        wires.put("mrtjp/projectred/ProjectRedTransmission_LcModEntry.class", entryClass("mrtjp/projectred/ProjectRedTransmission_LcModEntry"));
        Path a = jarWith(dir, "core.jar", core);
        Path b = jarWith(dir, "transmission.jar", wires);
        Path cache = Files.createDirectory(dir.resolve("cache"));
        SplitPackageResolver.Outcome out = SplitPackageResolver.resolve(List.of(a, b), cache);
        String moved = SplitPackageResolver.relocatedEntry("mrtjp/projectred/ProjectRedTransmission_LcModEntry");
        assertEquals("legacyconnector_entry/mrtjp_projectred_ProjectRedTransmission/ProjectRedTransmission_LcModEntry", moved);
        try (ZipFile owner = new ZipFile(out.jars().get(0).toFile()); ZipFile donor = new ZipFile(out.jars().get(1).toFile())) {
            assertNotNull(owner.getEntry("mrtjp/projectred/ProjectRedTransmission.class"));
            assertNotNull(owner.getEntry("mrtjp/projectred/ProjectRedCore_LcModEntry.class"));
            assertNull(owner.getEntry("mrtjp/projectred/ProjectRedTransmission_LcModEntry.class"));
            assertNull(donor.getEntry("mrtjp/projectred/ProjectRedTransmission_LcModEntry.class"));
            var entry = donor.getEntry(moved + ".class");
            assertNotNull(entry);
            org.objectweb.asm.tree.ClassNode n = new org.objectweb.asm.tree.ClassNode();
            new org.objectweb.asm.ClassReader(donor.getInputStream(entry).readAllBytes()).accept(n, 0);
            assertEquals(moved, n.name);
            assertEquals(1, n.visibleAnnotations.size());
            // its own class literal follows the move
            assertTrue(n.methods.get(0).instructions.toArray().length > 0);
            boolean selfLiteral = false;
            for (var insn : n.methods.get(0).instructions) {
                if (insn instanceof org.objectweb.asm.tree.LdcInsnNode ldc && ldc.cst instanceof org.objectweb.asm.Type ty) selfLiteral = ty.getInternalName().equals(moved);
            }
            assertTrue(selfLiteral);
        }
    }
}
