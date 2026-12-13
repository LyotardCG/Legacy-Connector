package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.OutputStreamAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * A console appender configured after the wrapper was installed writes into the wrapper. Its output must reach the real stream
 * once, and every other logger's events must keep showing (they were dropped as recursive appender calls before).
 */
class LegacyStdoutTest {
    private LoggerContext context;

    @AfterEach
    void stop() {
        if (context != null) context.stop();
    }

    /** Forwards to a target set after the appender is built (the appender and the wrapper need each other). */
    private static final class Forward extends OutputStream {
        volatile OutputStream target;

        @Override
        public void write(int b) throws java.io.IOException {
            target.write(b);
        }

        @Override
        public void write(byte[] b, int off, int len) throws java.io.IOException {
            target.write(b, off, len);
        }

        @Override
        public void flush() throws java.io.IOException {
            target.flush();
        }
    }

    @Test
    void appenderOnTheWrappedStreamKeepsEveryLogger() {
        ByteArrayOutputStream console = new ByteArrayOutputStream();
        PrintStream original = new PrintStream(console, true, StandardCharsets.UTF_8);
        Forward forward = new Forward();

        context = new LoggerContext("legacy-stdout-test");
        context.start();
        Configuration config = context.getConfiguration();
        Appender appender = OutputStreamAppender.newBuilder()
                .setName("Console")
                .setTarget(forward)
                .setLayout(PatternLayout.newBuilder().withPattern("[%c] %m%n").withConfiguration(config).build())
                .build();
        appender.start();
        config.addAppender(appender);
        LoggerConfig root = config.getRootLogger();
        for (String name : root.getAppenders().keySet()) root.removeAppender(name);
        root.addAppender(appender, Level.INFO, null);
        root.setLevel(Level.INFO);
        context.updateLoggers();

        PrintStream wrapped = LegacyStdout.wrap(original, context.getLogger("STDOUT"), false);
        forward.target = wrapped;

        context.getLogger("some.mod.Logger").info("an event of another logger");
        wrapped.println("a raw print");
        wrapped.flush();

        String out = console.toString(StandardCharsets.UTF_8);
        assertTrue(out.contains("[some.mod.Logger] an event of another logger"), out);
        assertTrue(out.contains("[STDOUT] a raw print"), out);
        assertTrue(out.indexOf("an event of another logger") == out.lastIndexOf("an event of another logger"), out);
    }
}
