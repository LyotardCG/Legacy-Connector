package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.filter.AbstractFilter;

/**
 * Ties an error that escapes from translated code (a 1.20.1 jar, or an older one hosted through the 1.20.1 pipeline) to its mod (C10: a server-wide stop that names no mod). A log filter on the root logger sees every
 * ERROR/FATAL event with a throwable (loading failures, "Failed to start the minecraft server", handler exceptions); when the stack or its causes pass through
 * a translated mod's module it logs one line naming the mod, the phase and, for a soft-link or missing-symbol error, the symbol, and (for a FATAL error or one
 * during loading or server start) marks the mod for the next launch's quarantine. It never swallows or alters the event.
 *
 * <p>Exceptions are not all equal. A link failure ({@link #isLinkFailure}: a missing class or member, a soft-link stand-in, another {@code LinkageError})
 * means the mod cannot run as translated here: removing it or installing what it needs helps, and a failed start quarantines it. Any other exception
 * (a {@code NullPointerException}, an {@code IllegalStateException}) is an error thrown in the mod's code that may as well come from another mod or from
 * the layer: it is reported with the frame it came from, and the mod is kept.
 */
public final class FailureAttribution1201 extends AbstractFilter {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Attribution");
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();
    private static volatile String phase = "loading";
    private static volatile boolean installed;

    private FailureAttribution1201() {
        super(Filter.Result.NEUTRAL, Filter.Result.NEUTRAL);
    }

    public static void install(net.minecraftforge.eventbus.api.IEventBus modBus) {
        if (installed) return;
        installed = true;
        try {
            if (LogManager.getContext(false) instanceof LoggerContext ctx) {
                ctx.getConfiguration().getRootLogger().addFilter(new FailureAttribution1201());
                ctx.updateLoggers();
            }
        } catch (RuntimeException | LinkageError e) {
            LOG.debug("failure attribution not installed", e);
        }
        modBus.addListener(net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent.class, e -> phase = "server start");
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.event.server.ServerStartedEvent.class, e -> phase = "running");
    }

    public static String phase() {
        return phase;
    }

    /** Tests and boundary code: the phase name used in messages. */
    public static void setPhase(String p) {
        phase = p;
    }

    @Override
    public Filter.Result filter(LogEvent event) {
        try {
            Throwable t = event.getThrown();
            if (t == null || !event.getLevel().isMoreSpecificThan(Level.ERROR)) return Filter.Result.NEUTRAL;
            if (event.getLoggerName() != null && event.getLoggerName().startsWith("LegacyConnector/Attribution")) return Filter.Result.NEUTRAL;
            attribute(t, event.getLevel().equals(Level.FATAL), String.valueOf(event.getMessage().getFormattedMessage()));
        } catch (RuntimeException | LinkageError ignored) {
            // a logging hook never fails the log call
        }
        return Filter.Result.NEUTRAL;
    }

    /** Names the mod behind {@code t}; returns it (null when no translated mod is on the stack). */
    public static String attribute(Throwable t, boolean fatal, String context) {
        String mod = ModOwners1201.of(t);
        if (mod == null) return null;
        String clientOnly = org.kylepitcock.legacyconnector.core.Quarantine.clientOnlyReason(t);
        if (clientOnly != null && !phase.equals("running")) {
            if (REPORTED.add(mod + "|" + clientOnly)) {
                LOG.warn("Legacy 1.20.1 mod '{}' is a client-only mod ({}); a dedicated server leaves it out from the next launch.", mod,
                        clientOnly.substring(org.kylepitcock.legacyconnector.core.Quarantine.CLIENT_ONLY.length()));
                org.kylepitcock.legacyconnector.core.Quarantine.mark(mod, clientOnly);
            }
            return mod;
        }
        String detail = describe(t);
        String key = mod + "|" + detail;
        if (REPORTED.add(key)) {
            String version = org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.sourceVersion(mod);
            if (isLinkFailure(t)) {
                LOG.error("Legacy {} mod '{}' cannot run here: {} during {} ({}). Remove this mod or install what it needs; "
                        + "Legacy Connector will leave it out on the next launch when the start fails.", version, mod, detail, phase, shorten(context));
                org.kylepitcock.legacyconnector.core.problems.LegacyProblems.record(org.kylepitcock.legacyconnector.core.problems.LegacyProblems.Kind.LOAD_FAILURE,
                        mod, detail, "during " + phase + "; remove this mod, or install the library it needs; see latest.log");
                boolean marks = fatal || !phase.equals("running") && context != null && (context.contains("Failed to start") || context.contains("Exception loading"));
                if (marks) org.kylepitcock.legacyconnector.core.Quarantine.mark(mod, detail);
            } else {
                String at = frameOf(t, mod);
                LOG.error("An exception was thrown in the code of legacy {} mod '{}' during {}: {}{} ({}). It is not a missing API, so the mod is kept; "
                        + "the cause may also be another mod or Legacy Connector. If it repeats, report it with latest.log.",
                        version, mod, phase, detail, at == null ? "" : " at " + at, shorten(context));
                org.kylepitcock.legacyconnector.core.problems.LegacyProblems.record(org.kylepitcock.legacyconnector.core.problems.LegacyProblems.Kind.RUNTIME_ERROR,
                        mod, detail, "during " + phase + (at == null ? "" : " at " + at) + "; see latest.log");
            }
        }
        return mod;
    }

    /**
     * True when {@code t} or one of its causes says the mod's code cannot be linked here: a soft-link stand-in was called, a class is missing
     * ({@code ClassNotFoundException}) or any {@code LinkageError} (missing member, verify error, illegal access, incompatible class change).
     */
    public static boolean isLinkFailure(Throwable t) {
        Throwable c = t;
        for (int i = 0; c != null && i < 16; i++, c = c.getCause() == c ? null : c.getCause()) {
            // a class whose static initializer threw earlier is not missing: the earlier exception is the cause, judged on its own
            if (c instanceof ExceptionInInitializerError || c instanceof NoClassDefFoundError && c.getMessage() != null && c.getMessage().startsWith("Could not initialize class")) continue;
            if (c instanceof SoftLinkException || c instanceof LinkageError || c instanceof ClassNotFoundException) return true;
        }
        return false;
    }

    /** The first frame of {@code mod}'s code on the innermost stack that has one ("pkg.Class.method:line"), or null. */
    static String frameOf(Throwable t, String mod) {
        String found = null;
        Throwable c = t;
        for (int i = 0; c != null && i < 16; i++, c = c.getCause() == c ? null : c.getCause()) {
            for (StackTraceElement f : c.getStackTrace()) {
                if (mod.equals(ModOwners1201.of(f))) {
                    found = f.getClassName() + "." + f.getMethodName() + (f.getLineNumber() > 0 ? ":" + f.getLineNumber() : "");
                    break;
                }
            }
        }
        return found;
    }

    /** "SoftLinkException: member" / "NoClassDefFoundError: missing class" / the innermost message. */
    static String describe(Throwable t) {
        Throwable c = t;
        Throwable soft = null;
        for (int i = 0; c != null && i < 16; i++, c = c.getCause() == c ? null : c.getCause()) {
            if (c instanceof SoftLinkException) soft = c;
        }
        if (soft instanceof SoftLinkException s) return "uses missing " + s.symbol();
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        String msg = root.getMessage() == null ? "" : root.getMessage().replaceAll("\\s+", " ").trim();
        if (root instanceof NoClassDefFoundError || root instanceof ClassNotFoundException) return "missing class " + msg.replace('/', '.');
        if (root instanceof NoSuchMethodError || root instanceof NoSuchFieldError || root instanceof AbstractMethodError || root instanceof IncompatibleClassChangeError)
            return "missing member " + msg.replace('/', '.');
        return root.getClass().getSimpleName() + (msg.isEmpty() ? "" : ": " + shorten(msg));
    }

    private static String shorten(String s) {
        if (s == null) return "";
        s = s.replaceAll("\\s+", " ").trim();
        return s.length() > 160 ? s.substring(0, 160) + "..." : s;
    }
}
