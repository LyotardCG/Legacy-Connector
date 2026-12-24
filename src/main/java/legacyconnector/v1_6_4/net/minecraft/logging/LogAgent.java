package legacyconnector.v1_6_4.net.minecraft.logging;

import java.util.logging.Level;
import java.util.logging.Logger;

/** 1.6.4's {@code LogAgent}: an {@link ILogAgent} writing to a {@code java.util.logging} logger (the one FML's log wrote to). */
public class LogAgent implements ILogAgent {
    // 1.6.4's fields, under their names and in their order: mods take the logger by reflection (Smart Moving's Install reads
    // "serverLogger" / field_98242_a / "a" and failed to construct while the shim called it "logger"); not final, a mod may set it
    private Logger serverLogger;
    private final String logFile;
    private final String loggerName;
    private final String loggerPrefix;

    private static final LogAgent WORLD = new LogAgent(Logger.getLogger("Minecraft"));

    public LogAgent(Logger logger) {
        this.serverLogger = logger;
        this.logFile = null;
        this.loggerName = logger == null ? null : logger.getName();
        this.loggerPrefix = null;
    }

    /** 1.6.4's constructor: the agent of a named {@code java.util.logging} logger (the log file itself is FML's). */
    public LogAgent(String loggerName, String loggerPrefix, String logFile) {
        this.serverLogger = Logger.getLogger(loggerName);
        this.logFile = logFile;
        this.loggerName = loggerName;
        this.loggerPrefix = loggerPrefix;
    }

    /** The agent every world returns from {@code getWorldLogAgent()}. */
    public static LogAgent world() {
        return WORLD;
    }

    @Override
    public Logger func_120013_a() {
        return serverLogger;
    }

    @Override
    public void logInfo(String message) {
        serverLogger.log(Level.INFO, message);
    }

    @Override
    public void logWarning(String message) {
        serverLogger.log(Level.WARNING, message);
    }

    @Override
    public void logWarningFormatted(String message, Object... args) {
        serverLogger.log(Level.WARNING, message, args);
    }

    @Override
    public void logWarningException(String message, Throwable t) {
        serverLogger.log(Level.WARNING, message, t);
    }

    @Override
    public void logSevere(String message) {
        serverLogger.log(Level.SEVERE, message);
    }

    @Override
    public void logSevereException(String message, Throwable t) {
        serverLogger.log(Level.SEVERE, message, t);
    }

    @Override
    public void logFine(String message) {
        serverLogger.log(Level.FINE, message);
    }
}
