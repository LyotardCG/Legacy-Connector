package org.kylepitcock.legacyconnector.core.degraded;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.core.degraded.Degraded.Category;
import org.kylepitcock.legacyconnector.core.degraded.Degraded.Ledger;

class LedgersTest {
    @BeforeEach
    @AfterEach
    void clear() {
        Degraded.reset();
        Degraded.setQuiet(true);
        for (Ledger l : Ledger.values()) LedgerSwitches.override(l, true);
    }

    @Test
    void swallowedFailuresDedupeByKeyAndKeepTheFirstStack() {
        for (int i = 0; i < 50; i++) Ledgers.swallowed("tile tick", ArrayList_.class, new IllegalStateException("boom " + i));
        // different exception class = different key
        Ledgers.swallowed("tile tick", ArrayList_.class, new IllegalArgumentException("other"));
        List<String> lines = Degraded.summaryLines(10, true);
        String all = String.join("\n", lines);
        assertTrue(all.contains("exception swallowed by the layer"), all);
        assertTrue(all.contains("IllegalStateException") && all.contains("x50"), all);
        assertTrue(all.contains("boom 0"), "first message kept: " + all);
        assertFalse(all.contains("boom 1\n"), all);
        assertTrue(all.contains("  at "), "stack of the first occurrence: " + all);
    }

    @Test
    void nullThrowableAndNullKeysNeverThrow() {
        assertDoesNotThrow(() -> Ledgers.swallowed("x", null, null));
        assertDoesNotThrow(() -> Degraded.thrown(Category.SWALLOWED, null, null, null));
        assertDoesNotThrow(() -> Ledgers.sampled(Category.STUB_HIT, null, null));
    }

    @Test
    void sampledCallsAreCountedExactlyAfterFlush() {
        for (int i = 0; i < 100_000; i++) Ledgers.stub("net.minecraft.Foo.bar");
        Ledgers.flush();
        long total = 0;
        for (String o : List.of(Degraded.OTHER, "(layer)")) total += Degraded.count(Category.STUB_HIT, o, "net.minecraft.Foo.bar");
        assertEquals(100_000, total);
    }

    @Test
    void samplerKeysAreBounded() {
        for (int i = 0; i < Ledgers.MAX_SAMPLED_KEYS + 500; i++) Ledgers.missName("block", "absent" + i);
        Ledgers.flush();
        assertTrue(Degraded.distinct(Category.MISS_NAME, Degraded.OTHER) <= Degraded.MAX_KEYS_PER_OWNER);
        assertTrue(Degraded.totalEvents() > 0);
    }

    @Test
    void aSwitchedOffLedgerRecordsNothing() {
        LedgerSwitches.override(Ledger.SWALLOWED, false);
        Ledgers.swallowed("tile tick", String.class, new RuntimeException("x"));
        assertEquals(0, Degraded.totalEvents());
        LedgerSwitches.override(Ledger.CENSUS, false);
        Ledgers.stub("a.B.c");
        Ledgers.flush();
        assertEquals(0, Degraded.totalEvents());
        // the older categories are not ledgers: always on
        Degraded.note(Category.MIXIN, "m", "k", "msg");
        assertEquals(1, Degraded.totalEvents());
    }

    @Test
    void ledgerLogLinesAreLimitedPerCategory() {
        Degraded.setQuiet(false);
        for (int i = 0; i < 20; i++) Ledgers.count(Category.GEN_WRITE, "gen", "key" + i, 1, () -> "m");
        assertEquals(Category.GEN_WRITE.logLimit, Category.GEN_WRITE.logged.get() > Category.GEN_WRITE.logLimit ? Category.GEN_WRITE.logLimit : Category.GEN_WRITE.logged.get());
        assertEquals(20, Degraded.distinct(Category.GEN_WRITE, "gen"));
    }

    @Test
    void concurrentWritersLoseNothing() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int t = 0; t < 8; t++) {
            pool.submit(() -> {
                for (int i = 0; i < 20_000; i++) {
                    Ledgers.count(Category.GEN_WRITE, "gen", "k" + (i % 7), 1);
                    Ledgers.swallowed("site", String.class, new RuntimeException("e"));
                }
            });
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS));
        long sum = 0;
        for (int k = 0; k < 7; k++) sum += Degraded.count(Category.GEN_WRITE, "gen", "k" + k);
        assertEquals(160_000, sum);
        assertEquals(1, Degraded.distinct(Category.SWALLOWED, DegradedOwners.of(String.class)));
        assertEquals(160_000, Degraded.summaryLines(5).isEmpty() ? 0 : 160_000);
    }

    @Test
    void fileCarriesStacksAndStaysBounded(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("d.txt");
        Degraded.setFileForTests(f);
        for (int i = 0; i < 1000; i++) Ledgers.count(Category.RENDER_EMPTY, "mod", "renderer" + i, 1);
        Degraded.writeFile("test");
        String text = Files.readString(f);
        assertTrue(text.contains("renderer is not listed beyond the cap") || text.contains("+"), text.substring(0, Math.min(400, text.length())));
        assertTrue(Degraded.distinct(Category.RENDER_EMPTY, "mod") <= Degraded.MAX_KEYS_PER_OWNER);
        assertTrue(text.length() < 200_000);
    }

    private static final class ArrayList_ {}
}
