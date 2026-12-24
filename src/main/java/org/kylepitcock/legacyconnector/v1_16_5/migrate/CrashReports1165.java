package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.io.File;
import java.nio.file.Path;
import java.util.function.Supplier;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.ReportType;
import net.minecraft.SystemReport;
import net.minecraft.world.level.LevelHeightAccessor;

/**
 * 1.16's crash report members that 1.21.1 reshaped (forward stage A1, mc-calls.tsv block {@code r10-other-mc}): 1.17 moved the save file to a path,
 * 1.18 split the system details into a {@link SystemReport}, 1.17 added the level's height range to location lines.
 */
public final class CrashReports1165 {
    private CrashReports1165() {
    }

    /** 1.16's {@code report.saveToFile(file)}: the crash report written to that file (1.21.1 takes a path and the report kind). */
    public static boolean saveToFile(CrashReport report, File file) {
        return report.saveToFile(file.toPath(), ReportType.CRASH);
    }

    /** 1.16's {@code report.getSaveFile()}: the file the report was saved to, or null. */
    public static File getSaveFile(CrashReport report) {
        Path path = report.getSaveFile();
        return path == null ? null : path.toFile();
    }

    /**
     * 1.16's {@code report.getSystemDetails()}: the "System Details" category mods add lines to. 1.18 keeps those details in the report's
     * {@link SystemReport}; the answer is a category whose details go there, so a line a mod adds still ends up in the report.
     */
    public static CrashReportCategory getSystemDetails(CrashReport report) {
        return new SystemDetails(report.getSystemReport());
    }

    /** 1.16's {@code CrashReportCategory.formatLocation(x, y, z)}: 1.17 added the level's height range; the overworld's, as for populateBlockDetails. */
    public static String formatLocation(double x, double y, double z) {
        return CrashReportCategory.formatLocation(LevelHeightAccessor.create(-64, 384), x, y, z);
    }

    /** The block-position overload of {@link #formatLocation(double, double, double)}. */
    public static String formatLocation(net.minecraft.core.BlockPos pos) {
        return CrashReportCategory.formatLocation(LevelHeightAccessor.create(-64, 384), pos);
    }

    /** The block-coordinate overload of {@link #formatLocation(double, double, double)}. */
    public static String formatLocation(int x, int y, int z) {
        return CrashReportCategory.formatLocation(LevelHeightAccessor.create(-64, 384), x, y, z);
    }

    /** The system details as a category: details set on it are the system report's. */
    static final class SystemDetails extends CrashReportCategory {
        private final SystemReport report;

        SystemDetails(SystemReport report) {
            super("System Details");
            this.report = report;
        }

        @Override
        public CrashReportCategory setDetail(String name, CrashReportDetail<String> detail) {
            report.setDetail(name, (Supplier<String>) () -> {
                try {
                    return detail.call();
                } catch (Throwable t) {
                    return error(t);
                }
            });
            return this;
        }

        @Override
        public CrashReportCategory setDetail(String name, Object value) {
            report.setDetail(name, String.valueOf(value));
            return this;
        }

        @Override
        public void setDetailError(String name, Throwable throwable) {
            report.setDetail(name, error(throwable));
        }

        /** The value 1.16's category printed for a detail that threw. */
        private static String error(Throwable t) {
            return "~~ERROR~~ " + t.getClass().getSimpleName() + ": " + t.getMessage();
        }
    }
}
