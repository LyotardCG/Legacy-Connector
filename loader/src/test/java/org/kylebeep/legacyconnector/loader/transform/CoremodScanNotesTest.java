package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CoremodScanNotesTest {
    private static final Path JAR = Path.of("there.jar");
    @TempDir
    Path cache;

    private CoremodScanNotes nextStart() {
        return new CoremodScanNotes(cache);
    }

    @Test
    void aScanWithoutTheClientJarIsRepeatedOnceTheJarIsThere() {
        nextStart().scanned("1.7.10", CoremodScanNotes.missing(null, null, "1.7.10"));
        assertTrue(nextStart().incomplete("1.7.10"));
        assertEquals(Set.of(), nextStart().retry(List.of("1.7.10"), mc -> CoremodScanNotes.missing(null, null, mc)), "still offline");
        assertTrue(nextStart().incomplete("1.7.10"));
        assertEquals(Set.of("1.7.10"), nextStart().retry(List.of("1.7.10"), mc -> CoremodScanNotes.missing(JAR, JAR, mc)));
        assertFalse(nextStart().incomplete("1.7.10"));
        assertEquals(Set.of(), nextStart().retry(List.of("1.7.10"), mc -> CoremodScanNotes.missing(JAR, JAR, mc)), "once");
    }

    @Test
    void aMissingForgeJarCountsWhereTheScanUsesOne() {
        assertEquals(Set.of("forge"), CoremodScanNotes.missing(JAR, null, "1.12.2"));
        assertEquals(Set.of(), CoremodScanNotes.missing(JAR, null, "1.6.4"));
        nextStart().scanned("1.12.2", CoremodScanNotes.missing(JAR, null, "1.12.2"));
        assertTrue(nextStart().incomplete("1.12.2"));
        assertEquals(Set.of("1.12.2"), nextStart().retry(List.of("1.12.2"), mc -> CoremodScanNotes.missing(JAR, JAR, mc)));
    }

    @Test
    void oneOfTwoMissingJarsIsWorthANewScan() {
        nextStart().scanned("1.7.10", CoremodScanNotes.missing(null, null, "1.7.10"));
        assertEquals(Set.of("1.7.10"), nextStart().retry(List.of("1.7.10"), mc -> CoremodScanNotes.missing(JAR, null, mc)));
    }

    @Test
    void theForgeJarAloneIsNotWorthANewScan() {
        // as the scan notes it: Forge's jar is not looked for without Minecraft's
        nextStart().scanned("1.7.10", CoremodScanNotes.missing(null, null, "1.7.10"));
        for (int start = 0; start < 2; start++) {
            assertEquals(Set.of(), nextStart().retry(List.of("1.7.10"), mc -> CoremodScanNotes.missing(null, JAR, mc)), "no scan without the Minecraft jar");
            assertTrue(nextStart().incomplete("1.7.10"));
        }
    }

    @Test
    void withoutCoremodsThereIsNothingToRepeat() {
        nextStart().scanned("1.7.10", CoremodScanNotes.missing(null, null, "1.7.10"));
        assertEquals(Set.of(), nextStart().retry(List.of("1.12.2"), mc -> Set.of()));
        assertFalse(nextStart().incomplete("1.7.10"));
    }

    @Test
    void aHostThatNeverAnswersHoldsAStartUpForAMomentOnly() throws Exception {
        try (ServerSocket silent = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) { // takes the connection and says nothing
            long start = System.nanoTime();
            assertFalse(CoremodScanNotes.answers("http://127.0.0.1:" + silent.getLocalPort() + "/client.jar", Duration.ofMillis(300)));
            assertTrue(System.nanoTime() - start < 3_000_000_000L);
        }
    }

    @Test
    void aHostThatAnswersOrRefusesIsKnownAtOnce() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", e -> {
            e.sendResponseHeaders(200, -1);
            e.close();
        });
        server.start();
        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/client.jar";
        assertTrue(CoremodScanNotes.answers(url, Duration.ofSeconds(20)));
        server.stop(0);
        assertFalse(CoremodScanNotes.answers(url, Duration.ofSeconds(20)));
    }

    @Test
    void aJarPutThereByHandIsFoundWithoutAskingAHost() {
        Properties off = new Properties();
        off.setProperty("coremods.downloadVanilla", "false");
        assertFalse(CoremodScanNotes.mayDownload(off));
        assertTrue(CoremodScanNotes.mayDownload(new Properties()));
        assertEquals(Set.of(), CoremodScanNotes.missingNow("1.7.10", true, mc -> JAR, mc -> JAR, url -> { throw new AssertionError(url); }, mc -> null, mc -> null));
        assertEquals(Set.of("minecraft", "forge"),
                CoremodScanNotes.missingNow("1.7.10", false, mc -> null, mc -> null, url -> { throw new AssertionError(url); }, mc -> JAR, mc -> JAR), "download switched off");
    }

    @Test
    void theDownloadIsTriedOnlyWhereTheHostAnswers() {
        assertEquals(Set.of("minecraft", "forge"),
                CoremodScanNotes.missingNow("1.7.10", true, mc -> null, mc -> null, url -> false, mc -> { throw new AssertionError(); }, mc -> { throw new AssertionError(); }));
        assertEquals(Set.of(), CoremodScanNotes.missingNow("1.7.10", true, mc -> null, mc -> null, url -> url.contains("mojang"), mc -> JAR, mc -> JAR));
        assertEquals(Set.of(), CoremodScanNotes.missingNow("1.7.10", true, mc -> JAR, mc -> null, url -> url.contains("minecraftforge"), mc -> JAR, mc -> JAR));
    }

    @Test
    void aCompleteScanLeavesNoFile() {
        nextStart().scanned("1.7.10", Set.of("forge"));
        nextStart().scanned("1.7.10", Set.of());
        assertFalse(Files.exists(cache.resolve(CoremodScanNotes.FILE)));
    }
}
