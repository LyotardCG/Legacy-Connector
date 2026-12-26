package org.kylebeep.legacyconnector.loader;

import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.List;

/** Forge 1.20.1 port: stands in for NeoForge's {@code ModLoadingIssue} (same factory and wither names). */
record LoadingIssue(boolean error, String message, List<Object> args, Path affectedPath, Throwable cause) {
    static LoadingIssue warning(String message, Object... args) {
        return new LoadingIssue(false, message, List.of(args), null, null);
    }

    static LoadingIssue error(String message, Object... args) {
        return new LoadingIssue(true, message, List.of(args), null, null);
    }

    LoadingIssue withAffectedPath(Path path) {
        return new LoadingIssue(error, message, args, path, cause);
    }

    LoadingIssue withCause(Throwable t) {
        return new LoadingIssue(error, message, args, affectedPath, t);
    }

    /** The message with its {0}-style arguments filled in. */
    String text() {
        try {
            return MessageFormat.format(message.replace("'", "''"), args.toArray());
        } catch (IllegalArgumentException e) {
            return message + " " + args;
        }
    }
}
