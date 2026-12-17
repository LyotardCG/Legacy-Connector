package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;

class TranslationDepsTest {
    @TempDir Path dir;

    private static Map<String, ClassInfo> peers(String... names) {
        Map<String, ClassInfo> m = new HashMap<>();
        for (String n : names) m.put(n, new ClassInfo(n, "java/lang/Object", java.util.List.of(), 1));
        return m;
    }

    /** The peer index of a launch: which jar stamp defines each class name. */
    private static TranslationDeps.Answers answers(Map<String, String> peerStamps, Map<String, String> other) {
        return (kind, q) -> switch (kind) {
            case "peer" -> peerStamps.getOrDefault(q, "-");
            case "native-presence" -> other.getOrDefault(q, "null");
            default -> null;
        };
    }

    @Test void lookupsAreRecordedAndHoldWhileTheirAnswersStayTheSame() throws Exception {
        Map<String, String> stamps = Map.of("lib/Base", "aaa");
        TranslationDeps deps = new TranslationDeps(answers(stamps, Map.of()));
        Map<String, ClassInfo> seen = deps.peers(peers("lib/Base", "other/Unused"));
        deps.during(() -> {
            assertNotNull(seen.get("lib/Base"));
            assertFalse(seen.containsKey("absent/Thing"));
            assertTrue(seen.keySet().contains("lib/Base"));
            TranslationDeps.record("native-presence", "nat/Lib", () -> "true");
            return null;
        });
        assertFalse(deps.whole());
        Path file = dir.resolve("a.jar.deps.txt");
        deps.write(file, new byte[] {1});
        String text = Files.readString(file);
        assertTrue(text.contains("peer\tlib/Base\taaa"), text);
        assertTrue(text.contains("peer\tabsent/Thing\t-"), text);
        assertFalse(text.contains("other/Unused"), text);

        // an unrelated mod added or removed: still holds
        assertNull(TranslationDeps.mismatch(file, answers(Map.of("lib/Base", "aaa", "new/Mod", "ccc"), Map.of("nat/Lib", "true")), new byte[] {2}));
        // the jar defining a used class changed: no longer holds
        assertEquals("peer lib/Base", TranslationDeps.mismatch(file, answers(Map.of("lib/Base", "bbb"), Map.of("nat/Lib", "true")), new byte[] {1}));
        // a class the translation found absent is now there
        assertEquals("peer absent/Thing", TranslationDeps.mismatch(file,
                answers(Map.of("lib/Base", "aaa", "absent/Thing", "ddd"), Map.of("nat/Lib", "true")), new byte[] {1}));
        // a native answer changed
        assertEquals("native-presence nat/Lib", TranslationDeps.mismatch(file, answers(stamps, Map.of("nat/Lib", "false")), new byte[] {1}));
    }

    @Test void iteratingThePeersReadsTheWholeSet() throws Exception {
        TranslationDeps deps = new TranslationDeps(answers(Map.of(), Map.of()));
        Map<String, ClassInfo> seen = deps.peers(peers("a/A", "b/B"));
        deps.during(() -> {
            for (String n : seen.keySet()) assertNotNull(n);
            return null;
        });
        assertTrue(deps.whole());
        Path file = dir.resolve("w.jar.deps.txt");
        deps.write(file, new byte[] {7});
        assertNull(TranslationDeps.mismatch(file, answers(Map.of(), Map.of()), new byte[] {7}));
        assertNotNull(TranslationDeps.mismatch(file, answers(Map.of(), Map.of()), new byte[] {8}));
    }

    @Test void noFileOrAnUnknownKindNeverHolds() throws Exception {
        assertFalse(TranslationDeps.holds(dir.resolve("missing.deps.txt"), answers(Map.of(), Map.of()), null));
        Path file = dir.resolve("k.deps.txt");
        Files.writeString(file, TranslationDeps.HEADER + "\nfuture-kind\tx\ty\n");
        assertNotNull(TranslationDeps.mismatch(file, answers(Map.of(), Map.of()), null));
    }

    @Test void recordingOutsideATranslationDoesNothing() {
        assertFalse(TranslationDeps.active());
        TranslationDeps.record("peer", "x", () -> { throw new AssertionError("answer built without a recorder"); });
    }

    @Test void theRecorderIsBoundOnlyToTheTranslatingThread() throws Exception {
        TranslationDeps deps = new TranslationDeps(answers(Map.of(), Map.of()));
        deps.during(() -> {
            var other = new java.util.concurrent.atomic.AtomicBoolean(true);
            Thread t = new Thread(() -> other.set(TranslationDeps.active()));
            t.start();
            t.join();
            assertFalse(other.get());
            assertTrue(TranslationDeps.active());
            return null;
        });
        assertFalse(TranslationDeps.active());
    }
}
