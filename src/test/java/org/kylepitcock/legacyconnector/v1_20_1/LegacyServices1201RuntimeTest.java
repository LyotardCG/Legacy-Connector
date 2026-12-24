package org.kylepitcock.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ModsFolder1201;

/** A legacy ModLauncher service gets onLoad then initialize; legacy code listing the mods folder sees the jars of the version folders. */
class LegacyServices1201RuntimeTest {
    /** A service of the old shape: no ModLauncher types are needed for the calls the runtime makes. */
    public static final class FakeService {
        static final List<String> CALLS = new ArrayList<>();
        static boolean checksSuccessful;

        public void onLoad(Object env, Set<String> others) {
            CALLS.add("onLoad");
        }

        public void initialize(Object env) {
            CALLS.add("initialize");
            checksSuccessful = true;
        }

        public List<Object> transformers() {
            return List.of();
        }
    }

    public static final class Failing {
        public void initialize(Object env) {
            throw new IllegalStateException("boom");
        }
    }

    @Test
    void aServiceRunsOnLoadThenInitializeOnTheGivenLoadersClass() {
        FakeService.CALLS.clear();
        assertTrue(LegacyServices1201.run(FakeService.class.getName(), null, getClass().getClassLoader()));
        assertEquals(List.of("onLoad", "initialize"), FakeService.CALLS);
        assertTrue(FakeService.checksSuccessful, "the state lands on the class the mods see");
        assertFalse(LegacyServices1201.run(Failing.class.getName(), null, getClass().getClassLoader()), "a failing service is reported, not thrown");
        assertFalse(LegacyServices1201.run("m.Absent", null, getClass().getClassLoader()));
    }

    @TempDir
    Path game;

    @Test
    void theModsFolderListsTheVersionFoldersJars() throws Exception {
        Path mods = Files.createDirectories(game.resolve("mods"));
        Files.createFile(mods.resolve("native.jar"));
        Path v1201 = Files.createDirectories(mods.resolve("1.20.1"));
        Files.createFile(v1201.resolve("companion-1.0.jar"));
        Files.createFile(v1201.resolve("notes.txt"));
        Files.createDirectories(mods.resolve("1.7.10")).resolve("old.jar").toFile().createNewFile();
        List<String> names = Arrays.stream(ModsFolder1201.listFiles(mods.toFile())).map(File::getName).sorted().toList();
        assertEquals(List.of("1.20.1", "1.7.10", "companion-1.0.jar", "native.jar"), names);
        Path other = Files.createDirectories(game.resolve("config"));
        Files.createFile(other.resolve("a.toml"));
        assertEquals(1, ModsFolder1201.listFiles(other.toFile()).length, "another folder is listed as it is");
    }
}
