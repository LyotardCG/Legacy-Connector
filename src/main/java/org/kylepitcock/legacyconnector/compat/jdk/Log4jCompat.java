package org.kylepitcock.legacyconnector.compat.jdk;

import java.io.Serializable;
import java.nio.charset.Charset;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.Layout;
import org.apache.logging.log4j.core.appender.RandomAccessFileAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.apache.logging.log4j.core.pattern.RegexReplacement;

/**
 * log4j 2.0-beta9 (1.7.10) factories that later log4j versions replaced by builders, as mods call them to add a log
 * file of their own (JourneyMap: the NoSuchMethodError made it tell the player that Forge was incompatible). The string
 * arguments are parsed as beta9 did.
 */
public final class Log4jCompat {
    private Log4jCompat() {}

    /** log4j's {@code Loader.getResource}: the given loader, else the context loader, else the one all legacy mods share. */
    public static java.net.URL getResource(String resource, ClassLoader defaultLoader) {
        java.net.URL url = null;
        ClassLoader context = Thread.currentThread().getContextClassLoader();
        if (context != null) url = ResourceCompat.getResource(context, resource);
        if (url == null && defaultLoader != null) url = ResourceCompat.getResource(defaultLoader, resource);
        if (url == null) url = ResourceCompat.getResource(Log4jCompat.class.getClassLoader(), resource);
        // null on purpose, as log4j answers a missing resource: a mod that creates its default config file first and opens the stream after
        // (Thermal Foundation's world generation files) then fails in its own code and leaves an EMPTY file that is never written again, so say so
        if (url == null && MISSING_LOGGED.add(resource)) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Resources").warn(
                    "A legacy mod asked log4j's Loader for the resource '{}' and it was not found: a mod that creates its target file before reading this "
                            + "resource leaves an empty file behind (delete empty files under config/ after fixing the cause)", resource);
        }
        return url;
    }

    private static final java.util.Set<String> MISSING_LOGGED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static PatternLayout createLayout(String pattern, Configuration config, RegexReplacement replace, String charsetName,
            String always) {
        PatternLayout.Builder b = PatternLayout.newBuilder().withConfiguration(config).withRegexReplacement(replace)
                .withAlwaysWriteExceptions(always == null || Boolean.parseBoolean(always));
        if (pattern != null) b.withPattern(pattern);
        if (charsetName != null && Charset.isSupported(charsetName)) b.withCharset(Charset.forName(charsetName));
        return b.build();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static RandomAccessFileAppender createAppender(String fileName, String append, String name, String immediateFlush,
            String ignore, Layout layout, Filter filter, String advertise, String advertiseURI, Configuration config) {
        if (name == null || fileName == null) return null;
        RandomAccessFileAppender.Builder b = RandomAccessFileAppender.newBuilder();
        b.setFileName(fileName).setAppend(append == null || Boolean.parseBoolean(append)).setAdvertise(Boolean.parseBoolean(advertise))
                .setAdvertiseURI(advertiseURI);
        b.withImmediateFlush(immediateFlush == null || Boolean.parseBoolean(immediateFlush)); // log4j 2.19 (Forge 1.20.1): with* builder names
        b.withName(name).withIgnoreExceptions(ignore == null || Boolean.parseBoolean(ignore)).setConfiguration(config);
        if (layout != null) b.withLayout((Layout<? extends Serializable>) layout);
        b.withFilter(filter);
        return b.build();
    }

    /** log4j 2.0-beta9's {@code Logger.log(Marker, fqcn, Level, Message, Throwable)}; later versions call it {@code logMessage} with the arguments reordered. */
    public static void log(org.apache.logging.log4j.core.Logger logger, org.apache.logging.log4j.Marker marker, String fqcn,
            org.apache.logging.log4j.Level level, org.apache.logging.log4j.message.Message message, Throwable t) {
        logger.logMessage(fqcn, level, marker, message, t);
    }
}
