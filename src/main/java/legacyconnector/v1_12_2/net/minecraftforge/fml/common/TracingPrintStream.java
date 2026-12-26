package legacyconnector.v1_12_2.net.minecraftforge.fml.common;

import java.io.PrintStream;
import org.apache.logging.log4j.Logger;

/** FML's stand-in for the standard output: each line goes to a logger with the class, method and line that printed it. */
public class TracingPrintStream extends PrintStream {
    /** Frames of this class and the stack trace itself. */
    private static final int DEPTH = 3;
    private final Logger logger;

    public TracingPrintStream(Logger logger, PrintStream original) {
        super(original);
        this.logger = logger;
    }

    @Override
    public void println(Object o) {
        logger.info(getPrefix() + o);
    }

    @Override
    public void println(String s) {
        logger.info(getPrefix() + s);
    }

    private String getPrefix() {
        StackTraceElement[] trace = Thread.currentThread().getStackTrace();
        StackTraceElement caller = trace[DEPTH];
        // the libraries' own print helpers stand between
        int more = caller.getClassName().startsWith("kotlin.io.") ? 2 : caller.getClassName().startsWith("java.lang.Throwable") ? 4 : 0;
        if (DEPTH + more < trace.length) caller = trace[DEPTH + more];
        return "[" + caller.getClassName() + ":" + caller.getMethodName() + ":" + caller.getLineNumber() + "]: ";
    }
}
