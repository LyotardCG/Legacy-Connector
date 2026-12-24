package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.CrashReport;
import net.minecraft.SharedConstants;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** 1.16's crash report members ({@link CrashReports1165}). */
class CrashReports1165Test {
    @BeforeAll
    static void version() {
        SharedConstants.tryDetectVersion();
    }

    @Test
    void savesToTheFileAndAnswersIt(@TempDir Path dir) throws Exception {
        CrashReport report = new CrashReport("test crash", new RuntimeException("boom"));
        assertNull(CrashReports1165.getSaveFile(report));
        File file = dir.resolve("crash-reports/crash.txt").toFile();
        assertTrue(CrashReports1165.saveToFile(report, file));
        assertEquals(file, CrashReports1165.getSaveFile(report));
        assertTrue(Files.readString(file.toPath()).contains("test crash"));
    }

    @Test
    void systemDetailsGoIntoTheReport() {
        CrashReport report = new CrashReport("test crash", new RuntimeException("boom"));
        CrashReports1165.getSystemDetails(report).setDetail("Crashes Since Restart", () -> "3");
        CrashReports1165.getSystemDetails(report).setDetail("Plain", (Object) 7);
        String text = report.getFriendlyReport(net.minecraft.ReportType.CRASH);
        assertTrue(text.contains("Crashes Since Restart: 3"), text);
        assertTrue(text.contains("Plain: 7"), text);
    }

    @Test
    void formatsALocationAsTheGameDoes() {
        String line = CrashReports1165.formatLocation(1.5, 70, -2.25);
        assertTrue(line.startsWith("1.50,70.00,-2.25 - World: (1,70,-3)"), line);
    }
}
