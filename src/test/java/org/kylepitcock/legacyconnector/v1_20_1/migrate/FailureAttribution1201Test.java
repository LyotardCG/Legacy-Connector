package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FailureAttribution1201Test {
    @Test
    void linkFailuresAreTheOnesAMissingApiExplains() {
        assertTrue(FailureAttribution1201.isLinkFailure(new NoSuchMethodError("a.B.c()V")));
        assertTrue(FailureAttribution1201.isLinkFailure(new RuntimeException("wrapped", new NoClassDefFoundError("a/B"))));
        assertTrue(FailureAttribution1201.isLinkFailure(new IllegalAccessError("private field")));
        assertTrue(FailureAttribution1201.isLinkFailure(new ClassNotFoundException("a.B")));
    }

    @Test
    void otherExceptionsAreNotLinkFailures() {
        assertFalse(FailureAttribution1201.isLinkFailure(new NullPointerException()));
        assertFalse(FailureAttribution1201.isLinkFailure(new IllegalStateException("x", new IllegalArgumentException("y"))));
        // a static initializer that threw: the exception inside decides, and so does the later "Could not initialize class"
        assertFalse(FailureAttribution1201.isLinkFailure(new ExceptionInInitializerError(new NullPointerException())));
        assertFalse(FailureAttribution1201.isLinkFailure(new NoClassDefFoundError("Could not initialize class a.B")));
        assertTrue(FailureAttribution1201.isLinkFailure(new ExceptionInInitializerError(new NoSuchFieldError("a.B.c"))));
    }

    @Test
    void describeNamesTheInnermostCause() {
        assertEquals("missing member a.B.c()V", FailureAttribution1201.describe(new RuntimeException(new NoSuchMethodError("a/B.c()V"))));
        assertEquals("NullPointerException: boom", FailureAttribution1201.describe(new IllegalStateException("outer", new NullPointerException("boom"))));
    }

    private static StackTraceElement frame(String module, String cls) {
        return new StackTraceElement("TRANSFORMER", module, "1", cls, "m", "F.java", 1);
    }

    private static <T extends Throwable> T raisedAt(T t, StackTraceElement... frames) {
        t.setStackTrace(frames);
        return t;
    }

    /**
     * A native mod's optional compat looks a member of another mod up by name and logs the failure itself: the legacy mod whose code was running further
     * down the stack (it first touched the class with that compat) is not blamed. A missing implementation, or a lookup by Minecraft code, still counts.
     */
    @Test
    void aNativeModsOwnFailedLookupIsNotTheLegacyModsMissingApi() {
        StackTraceElement jdk = new StackTraceElement("java.lang.invoke.MemberName$Factory", "resolve", null, 1);
        StackTraceElement iris = frame("iris", "net.example.shadows.ShadowRenderer");
        StackTraceElement legacy = frame("legacymod", "legacy.mod.SkyRenderer");
        Throwable lookup = raisedAt(new NoSuchMethodException("no such method"), jdk, iris, legacy);
        lookup.initCause(raisedAt(new NoSuchMethodError("x.Y.z()V"), jdk, jdk, iris, legacy));
        assertTrue(FailureAttribution1201.lookupFailedInNativeMod(lookup));
        assertFalse(FailureAttribution1201.lookupFailedInNativeMod(raisedAt(new NoSuchMethodError("x"), frame("minecraft", "net.minecraft.A"), legacy)));
        assertFalse(FailureAttribution1201.lookupFailedInNativeMod(raisedAt(new AbstractMethodError("x"), iris, legacy)));
    }

    @Test
    void noTranslatedModOnTheStackBlamesNobody() {
        // frames of this test run on the app class loader, not FML's TRANSFORMER: no mod is named (a native mod is not either, see ModOwners1201)
        assertNull(ModOwners1201.of(new NullPointerException()));
    }
}
