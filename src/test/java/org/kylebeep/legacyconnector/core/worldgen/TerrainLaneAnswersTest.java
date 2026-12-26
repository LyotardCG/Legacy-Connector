package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TerrainLaneAnswersTest {
    @TempDir
    Path dir;

    private static String key(String what) {
        return new TerrainLaneKey().add("test", what).hex();
    }

    @Test
    void keepsAnAnswerForItsKeyOnly() throws IOException {
        var answers = new TerrainLaneAnswers(dir.resolve("lanes"), "world a");
        assertNull(answers.read(key("1")));
        answers.write(key("1"), new TerrainLaneAnswers.Answer(true, 1));
        assertEquals(new TerrainLaneAnswers.Answer(true, 1), answers.read(key("1")));
        assertNull(answers.read(key("2")));
        assertNull(answers.read(null));
        assertNull(new TerrainLaneAnswers(dir.resolve("lanes"), "world b").read(key("1")));
        answers.write(key("2"), new TerrainLaneAnswers.Answer(false, 0));
        assertNull(answers.read(key("1")));
        assertFalse(answers.read(key("2")).yes());
        answers.write(null, new TerrainLaneAnswers.Answer(true, 1));
        assertFalse(answers.read(key("2")).yes());
        answers.forget();
        assertNull(answers.read(key("2")));
        try (var files = Files.list(dir.resolve("lanes"))) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void aYesIsSettledAfterEnoughSessions() throws IOException {
        var answers = new TerrainLaneAnswers(dir, "w");
        for (int i = 1; i <= TerrainLaneAnswers.ENOUGH + 1; i++) {
            answers.write(key("k"), new TerrainLaneAnswers.Answer(true, i));
            assertEquals(i >= TerrainLaneAnswers.ENOUGH, answers.read(key("k")).settled());
        }
        assertTrue(new TerrainLaneAnswers.Answer(false, 0).settled());
    }

    @Test
    void aDamagedOrOldFileIsNoAnswer() throws IOException {
        var answers = new TerrainLaneAnswers(dir, "w");
        String key = key("k");
        answers.write(key, new TerrainLaneAnswers.Answer(false, 0));
        List<String> no = Files.readAllLines(answers.file());
        answers.write(key, new TerrainLaneAnswers.Answer(true, 3));
        byte[] good = Files.readAllBytes(answers.file());
        for (int i = 0; i < good.length; i++) {
            byte[] bad = good.clone();
            bad[i] ^= 1;
            Files.write(answers.file(), bad);
            assertNull(answers.read(key), "byte " + i);
        }
        for (int n = 0; n < good.length - 2; n++) { // cut off anywhere before the last line end
            Files.write(answers.file(), java.util.Arrays.copyOf(good, n));
            assertNull(answers.read(key), n + " bytes");
        }
        Files.write(answers.file(), List.of(no.get(0), no.get(1), "yes 3", no.get(3))); // a no edited into a yes
        assertNull(answers.read(key));
        Files.write(answers.file(), List.of("legacyconnector terrain lanes 0", no.get(1), no.get(2), no.get(3)));
        assertNull(answers.read(key));
        Files.write(answers.file(), good);
        assertEquals(3, answers.read(key).sessions());
    }

    private Path jar(String name, String content) throws IOException {
        Path p = dir.resolve(name);
        try (var out = new ZipOutputStream(Files.newOutputStream(p))) {
            out.putNextEntry(new ZipEntry("a.class"));
            out.write(content.getBytes());
            out.closeEntry();
        }
        return p;
    }

    private static String code(Path p) throws IOException {
        return new TerrainLaneKey().addCode("mod", p).hex();
    }

    @Test
    void codeCountsByContent() throws IOException {
        String one = code(jar("a.jar", "one"));
        assertEquals(one, code(jar("b.jar", "one")));
        assertNotEquals(one, code(jar("a.jar", "two"))); // same size, same name
        Path plain = Files.writeString(dir.resolve("c.jar"), "no archive");
        String before = code(plain);
        Files.writeString(plain, "no Archive");
        assertNotEquals(before, code(plain));
        assertThrows(IOException.class, () -> code(dir.resolve("missing.jar")));
        assertNotEquals(new TerrainLaneKey().add("a", "bc").hex(), new TerrainLaneKey().add("ab", "c").hex());
    }

    private String config() throws IOException {
        Set<String> modern = Set.of("viewer", "sodium-ish");
        return new TerrainLaneKey().addFolder("config", dir.resolve("config"), p -> TerrainLaneKey.configCounts(p, modern::contains), true).hex();
    }

    @Test
    void configCountsByContentWithoutModernModsFiles() throws IOException {
        String none = config(); // no folder yet
        Path config = Files.createDirectories(dir.resolve("config/oldmod/sub"));
        Path cfg = Files.writeString(config.resolve("worldgen.cfg"), "# hills\nheight=1");
        String first = config();
        assertNotEquals(none, first);
        Files.setLastModifiedTime(cfg, FileTime.fromMillis(1_000_000)); // mods write their files again at every start
        assertEquals(first, config());
        Files.createDirectories(dir.resolve("config/viewer/world"));
        Files.writeString(dir.resolve("config/viewer/world/history.ini"), "x");
        Files.writeString(dir.resolve("config/viewer-client.toml"), "x");
        Files.writeString(dir.resolve("config/sodium-ish.json"), "x");
        assertEquals(first, config());
        Files.writeString(cfg, "# hills\nheight=2");
        assertNotEquals(first, config());
        Files.writeString(cfg, "# hills\nheight=1");
        assertEquals(first, config());
        Path props = Files.writeString(dir.resolve("config/old.properties"), "#Tue Dec 22 10:00:00 2026\na=1\n");
        String second = config();
        assertNotEquals(first, second);
        Files.writeString(props, "#Wed Dec 23 10:00:00 2026\na=1\n");
        assertEquals(second, config());
        Files.writeString(props, "#Wed Dec 23 10:00:00 2026\na=2\n");
        assertNotEquals(second, config());
    }
}
