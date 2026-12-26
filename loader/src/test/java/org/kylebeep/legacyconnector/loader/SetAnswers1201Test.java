package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.transform.LegacyJarTransformer;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** The answers a launch gives to the questions of cached 1.20.1 translations change with everything the translation could have seen. */
class SetAnswers1201Test {
    @TempDir Path dir;

    private LegacyJar jar(String name, String... classes) throws Exception {
        Path file = dir.resolve(name);
        try (OutputStream out = Files.newOutputStream(file); ZipOutputStream zip = new ZipOutputStream(out)) {
            for (String c : classes) {
                zip.putNextEntry(new ZipEntry(c + ".class"));
                zip.write(plain(c));
            }
        }
        LegacyJar jar = new LegacyJar(file);
        jar.version = LegacyVersion.V1_20_1;
        return jar;
    }

    private static byte[] plain(String name) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        w.visitEnd();
        return w.toByteArray();
    }

    private LegacyJar mixinJar(String name, String mixin, String target, String method) throws Exception {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, mixin, null, "java/lang/Object", null);
        var a = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false).visitArray("value");
        a.visit(null, Type.getObjectType(target));
        a.visitEnd();
        var m = w.visitMethod(Opcodes.ACC_PUBLIC, method, "()V", null, null);
        m.visitCode();
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 1);
        m.visitEnd();
        w.visitEnd();
        Path file = dir.resolve(name);
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
            zip.putNextEntry(new ZipEntry(mixin + ".class"));
            zip.write(w.toByteArray());
        }
        LegacyJar jar = new LegacyJar(file);
        jar.version = LegacyVersion.V1_20_1;
        return jar;
    }

    private SetAnswers1201 launch(LegacyJar... jars) throws Exception {
        ShimIndex index = ShimIndex.read(new ByteArrayInputStream(new byte[0]));
        return new SetAnswers1201(new LegacyJarTransformer(index, SetAnswers1201Test.class.getClassLoader()), () -> List.of(jars),
                p -> SplitPackageResolver.sha256().digest(Files.readAllBytes(p)), dir.resolve("cache"), "test", () -> {});
    }

    @Test void aPeerIsItsJarsContentAndSourceVersion() throws Exception {
        LegacyJar lib = jar("lib.jar", "lib/a/Base");
        String first = launch(lib).answer("peer", "lib/a/Base");
        assertNotEquals("-", first);
        assertEquals("-", launch(lib).answer("peer", "lib/a/Gone"));
        assertEquals(first, launch(jar("new.jar", "other/b/Mod"), lib).answer("peer", "lib/a/Base"), "an unrelated jar");
        lib.sourceVersion = LegacyVersion.V1_18_2;
        assertNotEquals(first, launch(lib).answer("peer", "lib/a/Base"), "the same bytes read as another version");
        assertNotEquals(first, launch(jar("lib.jar", "lib/a/Base", "lib/a/More")).answer("peer", "lib/a/Base"));
    }

    @Test void whereTwoJarsHoldAClassTheOrderAndTheWinnersCountMatter() throws Exception {
        LegacyJar a = jar("a.jar", "lib/a/Base"), b = jar("b.jar", "lib/a/Base", "b/x/Own");
        assertNotEquals(launch(a, b).answer("peer", "lib/a/Base"), launch(b, a).answer("peer", "lib/a/Base"));
    }

    @Test void theAskingTranslationDoesNotRecordHowAnIndexIsBuilt() throws Exception {
        SetAnswers1201 answers = launch(mixinJar("m.jar", "m/x/LevelMixin", "game/Level", "extra"));
        var deps = new org.kylebeep.legacyconnector.loader.transform.TranslationDeps(answers);
        deps.during(() -> {
            assertNotNull(answers.runtimeProviders());
            return answers.answer("mixin-adds", "game/Level") + answers.answer("peer", "m/x/LevelMixin");
        });
        assertTrue(deps.answers().isEmpty(), deps.answers().toString());
    }

    @Test void mixinsAreAnsweredPerMemberAndFromTheKeptFacts() throws Exception {
        LegacyJar m = mixinJar("m.jar", "m/x/LevelMixin", "game/Level", "extra"), other = jar("o.jar", "o/x/Mod");
        String first = launch(m, other).answer("mixin-adds", "game/Level extra()V");
        assertNotEquals("-", first);
        assertEquals("-", launch(m).answer("mixin-adds", "game/Item extra()V"));
        assertEquals(first, launch(m).answer("mixin-adds", "game/Level extra()V"), "a jar without mixins there says nothing");
        assertNotEquals(first, launch(mixinJar("m.jar", "m/x/LevelMixin", "game/Level", "renamed")).answer("mixin-adds", "game/Level extra()V"));
        m = mixinJar("m.jar", "m/x/LevelMixin", "game/Level", "extra"); // the renamed one was written over it
        LegacyJar more = mixinJar("more.jar", "n/x/LevelMixin", "game/Level", "unrelated");
        assertEquals(first, launch(m, more).answer("mixin-adds", "game/Level extra()V"), "another mod's mixin on the class adds something else");
        assertNotEquals(launch(m).answer("mixin-adds", "game/Level"), launch(m, more).answer("mixin-adds", "game/Level"), "whether any mixin adds anything");
        LegacyJar grown = jar("g.jar", "g/x/Mod"), grownToo = jar("g2.jar", "g/x/Mod", "g/x/More");
        assertEquals(launch(m, grown).answer("mixin-adds", "game/Level extra()V"), launch(m, grownToo).answer("mixin-adds", "game/Level extra()V"));
        // facts whose own questions have another answer now are read again
        String again = launch(m).answer("mixin-adds", "game/Level extra()V");
        Path facts;
        try (var files = Files.list(dir.resolve("cache/mixin-facts"))) {
            facts = files.toList().get(0);
        }
        Files.write(facts, List.of("?native-modid\tsome-mod\ttrue", "x\tgame/Level\twrong"), StandardCharsets.UTF_8);
        assertEquals(again, launch(m).answer("mixin-adds", "game/Level extra()V"));
    }

    /** Every file of the kept facts with its content, and the answers, for one reading thread or several. */
    private List<String> readOn(int threads, String cache, LegacyJar... jars) throws Exception {
        ShimIndex index = ShimIndex.read(new ByteArrayInputStream(new byte[0]));
        SetAnswers1201 answers = new SetAnswers1201(new LegacyJarTransformer(index, SetAnswers1201Test.class.getClassLoader()), () -> List.of(jars),
                p -> SplitPackageResolver.sha256().digest(Files.readAllBytes(p)), dir.resolve(cache), "test", () -> {}, threads);
        List<String> out = new java.util.ArrayList<>();
        out.add(answers.answer("mixin-adds", "game/Level"));
        out.add(answers.answer("mixin-adds", "game/Level extra7()V"));
        out.add(String.valueOf(answers.runtimeProviders()));
        try (var files = Files.walk(dir.resolve(cache))) {
            for (Path f : files.filter(Files::isRegularFile).sorted().toList()) out.add(dir.resolve(cache).relativize(f) + "=" + Files.readString(f));
        }
        return out;
    }

    @Test void severalReadingThreadsGiveTheAnswersAndTheFilesOfOne() throws Exception {
        List<LegacyJar> jars = new java.util.ArrayList<>();
        for (int i = 0; i < 24; i++) jars.add(mixinJar("m" + i + ".jar", "m" + i % 20 + "/x/LevelMixin", "game/Level", "extra" + i));
        Files.copy(dir.resolve("m3.jar"), dir.resolve("copy.jar")); // the same content twice: one file of facts
        LegacyJar copy = new LegacyJar(dir.resolve("copy.jar"));
        copy.version = LegacyVersion.V1_20_1;
        jars.add(copy);
        Files.write(dir.resolve("broken.jar"), new byte[] {1, 2, 3});
        LegacyJar broken = new LegacyJar(dir.resolve("broken.jar"));
        broken.version = LegacyVersion.V1_20_1;
        jars.add(5, broken);
        LegacyJar[] set = jars.toArray(new LegacyJar[0]);
        List<String> one = readOn(1, "one", set), many = readOn(8, "many", set);
        assertEquals(one, many);
        assertTrue(one.get(0).contains("unread") && one.get(0).contains("broken.jar"), one.get(0));
        assertEquals(2 + 1 + 2 * 24, one.size(), "one file per content and kind, none for the jar that cannot be read");
    }

    @Test void aMixinAddsWhatItsInterfacesDeclare() throws Exception {
        ClassWriter api = new ClassWriter(0);
        api.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, "k/Api", null, "java/lang/Object", null);
        api.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "k$data", "()I", null, null).visitEnd();
        api.visitEnd();
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "k/mixin/LevelMixin", null, "java/lang/Object", new String[] {"k/Api"});
        var a = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false).visitArray("value");
        a.visit(null, Type.getObjectType("game/Level"));
        a.visitEnd();
        w.visitEnd();
        Path file = dir.resolve("k.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
            zip.putNextEntry(new ZipEntry("k/Api.class"));
            zip.write(api.toByteArray());
            zip.putNextEntry(new ZipEntry("k/mixin/LevelMixin.class"));
            zip.write(w.toByteArray());
        }
        LegacyJar jar = new LegacyJar(file);
        jar.version = LegacyVersion.V1_20_1;
        assertEquals("k/mixin/LevelMixin", launch(jar).answer("mixin-adds", "game/Level k$data()I"));
        assertEquals("-", launch(jar).answer("mixin-adds", "game/Level k$other()I"));
    }
}
