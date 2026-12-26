package legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** FML's early log (the "FML" logger), also in 1.8 to 1.11. */
public class FMLRelaunchLog {
    public static final FMLRelaunchLog log = new FMLRelaunchLog();
    public static Side side = FMLLaunchHandler.side();
    private final Logger myLog = LogManager.getLogger("FML");

    public static void configureLogging() {
    }

    public Logger getLogger() {
        return myLog;
    }

    public static void log(String targetLog, Level level, String format, Object... data) {
        LogManager.getLogger(targetLog).log(level, text(format, data));
    }

    public static void log(Level level, String format, Object... data) {
        log.myLog.log(level, text(format, data));
    }

    public static void log(String targetLog, Level level, Throwable ex, String format, Object... data) {
        LogManager.getLogger(targetLog).log(level, text(format, data), ex);
    }

    public static void log(Level level, Throwable ex, String format, Object... data) {
        log.myLog.log(level, text(format, data), ex);
    }

    public static void severe(String format, Object... data) {
        log(Level.ERROR, format, data);
    }

    public static void warning(String format, Object... data) {
        log(Level.WARN, format, data);
    }

    public static void info(String format, Object... data) {
        log(Level.INFO, format, data);
    }

    public static void fine(String format, Object... data) {
        log(Level.DEBUG, format, data);
    }

    public static void finer(String format, Object... data) {
        log(Level.TRACE, format, data);
    }

    public static void finest(String format, Object... data) {
        log(Level.TRACE, format, data);
    }

    /** A pattern that does not fit its arguments is logged as it is: the caller must not fail over a message. */
    private static String text(String format, Object... data) {
        try {
            return String.format(format, data);
        } catch (RuntimeException e) {
            return format + " " + java.util.Arrays.toString(data);
        }
    }
}
