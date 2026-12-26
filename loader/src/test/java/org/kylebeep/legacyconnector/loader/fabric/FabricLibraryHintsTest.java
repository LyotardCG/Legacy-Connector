package org.kylebeep.legacyconnector.loader.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FabricLibraryHintsTest {
    private static final String PORTING = "io/github/fabricators_of_create/porting_lib/";

    private static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.ISO_8859_1);
    }

    private static Path jar(Path file, String json, String manifest, Map<String, byte[]> more) throws Exception {
        Map<String, byte[]> entries = new LinkedHashMap<>(more);
        entries.put("fabric.mod.json", bytes(json));
        entries.put("META-INF/MANIFEST.MF", bytes("Manifest-Version: 1.0\r\n" + manifest + "\r\n"));
        return Files.write(file, FabricTranslator.zip(entries));
    }

    private static String tooNew(Path jar, String loader) {
        return FabricLibraryHints.tooNew(jar, FabricMetadata.of(jar), loader);
    }

    @Test
    void aJarForANewerFabricLoaderIsNamedWithWhatToInstall(@TempDir Path temp) throws Exception {
        Path connector = Files.write(temp.resolve("c.jar"), FabricTranslator.zip(Map.of("META-INF/MANIFEST.MF",
                bytes("Manifest-Version: 1.0\r\nAutomatic-Module-Name: org.sinytra.connector\r\nFabric-Loader-Version: 0.19.3\r\n\r\n"))));
        Path kotlin = jar(temp.resolve("k.jar"), "{\"id\":\"fabric-language-kotlin\",\"name\":\"Fabric Language Kotlin\",\"version\":\"1.14.4\",\"depends\":{\"fabricloader\":\">=0.19.5\"}}",
                "Fabric-Loader-Version: 0.19.5\r\nFabric-Mapping-Namespace: official\r\n", Map.of());
        String loader = FabricLibraryHints.connectorLoader(List.of(kotlin, connector));
        assertEquals("0.19.3", loader);
        String line = tooNew(kotlin, loader);
        assertTrue(line.contains("Fabric Language Kotlin 1.14.4") && line.contains(">=0.19.5") && line.contains("0.19.3") && line.contains("1.13.x"), line);
        // Connector does not say its version: the names of the jar's code still tell
        assertTrue(tooNew(kotlin, null).contains("official"));
        Path old = jar(temp.resolve("o.jar"), "{\"id\":\"fabric-language-kotlin\",\"version\":\"1.13.14\",\"depends\":{\"fabricloader\":\">=0.16.9\"}}", "", Map.of());
        assertNull(tooNew(old, loader));
        assertNull(tooNew(jar(temp.resolve("n.jar"), "{\"id\":\"x\",\"version\":\"1\"}", "Fabric-Mapping-Namespace: intermediary\r\n", Map.of()), loader));
    }

    @Test
    void aLibraryOftenUsedOptionallyIsNeededOnlyByAnEntryPointThatDoesNotAsk(@TempDir Path temp) throws Exception {
        byte[] uses = bytes("\u0001\0\1Lcom/illusivesoulworks/polymorph/api/common/base/IPolymorphCommon;"), asks = bytes("\u0001\0\u0009polymorph");
        String json = "{\"id\":\"%s\",\"version\":\"1\",\"entrypoints\":{\"main\":[\"my.Mod\",{\"adapter\":\"kotlin\",\"value\":\"my.Other\"}]}}";
        Path needs = jar(temp.resolve("needs.jar"), json.formatted("needs"), "", Map.of("my/Mod.class", bytes("x"), "my/Other.class", uses));
        Path elsewhere = jar(temp.resolve("elsewhere.jar"), json.formatted("elsewhere"), "", Map.of("my/Mod.class", bytes("x"), "my/Compat.class", uses));
        Path careful = jar(temp.resolve("careful.jar"), json.formatted("careful"), "", Map.of("my/Mod.class", uses, "my/Util.class", asks));
        assertEquals(Map.of(needs, "Polymorph"), FabricLibraryHints.missing(stamps(needs, elsewhere, careful), List.of(), temp.resolve("uses.tsv")));
    }

    private static Map<Path, String> stamps(Path... jars) {
        Map<Path, String> out = new LinkedHashMap<>();
        for (Path jar : jars) out.put(jar, jar.getFileName().toString());
        return out;
    }

    @Test
    void aModThatExpectsAnotherModToBringALibraryIsNamed(@TempDir Path temp) throws Exception {
        Map<String, byte[]> code = Map.of("my/Mod.class", bytes("\u0001L" + PORTING + "util/Thing;")), lib = Map.of(PORTING + "util/Thing.class", bytes("x"));
        Path user = jar(temp.resolve("user.jar"), "{\"id\":\"user\",\"version\":\"1\"}", "", code);
        Path optional = jar(temp.resolve("optional.jar"), "{\"id\":\"optional\",\"version\":\"1\",\"suggests\":{\"porting_lib_base\":\"*\"}}", "", code);
        Path plain = jar(temp.resolve("plain.jar"), "{\"id\":\"plain\",\"version\":\"1\"}", "", Map.of("my/Other.class", bytes("x")));
        Path cache = temp.resolve("uses.tsv");
        assertEquals(Map.of(user, "Porting Lib"), FabricLibraryHints.missing(stamps(user, optional, plain), List.of(), cache));
        assertEquals(Map.of(user, "Porting Lib"), FabricLibraryHints.missing(stamps(user, optional, plain), List.of(), cache), "from the kept file");
        // nested in the mod itself, in another mod of the set, or in an installed one
        Path nested = temp.resolve("nested.jar");
        Map<String, byte[]> both = new LinkedHashMap<>(code);
        both.put("META-INF/jars/lib.jar", FabricTranslator.zip(lib));
        jar(nested, "{\"id\":\"nested\",\"version\":\"1\"}", "", both);
        assertEquals(Set.of(), FabricLibraryHints.uses(nested, FabricMetadata.of(nested)));
        assertEquals(Map.of(), FabricLibraryHints.missing(stamps(user, nested), List.of(), cache));
        assertEquals(Map.of(), FabricLibraryHints.missing(stamps(user), List.of(nested), cache));
    }
}
