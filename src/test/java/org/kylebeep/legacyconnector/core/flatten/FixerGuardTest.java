package org.kylebeep.legacyconnector.core.flatten;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** A rewrite another one waits for without end must not hold up the game's start. */
class FixerGuardTest {
    private final long limit = FixerGuard.limitMs;

    @AfterEach
    void reset() {
        FixerGuard.reset();
        FixerGuard.limitMs = limit;
    }

    @Test
    void anAnswerThatNeverComesIsGivenUpAndNotAskedForAgain() {
        FixerGuard.limitMs = 100;
        assertEquals("old", FixerGuard.run("a test", () -> new CompletableFuture<String>().join(), () -> "old"));
        assertEquals("old", FixerGuard.run("a test", () -> fail("asked again"), () -> "old"));
    }

    @Test
    void anErrorThatAbandonedARewriteEndsItTooButBadDataDoesNot() {
        assertThrows(IllegalStateException.class, () -> FixerGuard.run("a test", () -> { throw new IllegalStateException("bad data"); }, () -> "old"));
        assertEquals("new", FixerGuard.run("a test", () -> "new", () -> "old"));
        var abandoned = new IllegalArgumentException("Focused type doesn't match.");
        abandoned.setStackTrace(new StackTraceElement[] {new StackTraceElement("com.mojang.datafixers.types.Type", "rewrite", "Type.java", 203)});
        assertEquals("old", FixerGuard.run("a test", () -> { throw abandoned; }, () -> "old"));
        assertEquals("old", FixerGuard.run("a test", () -> fail("asked again"), () -> "old"));
    }
}
