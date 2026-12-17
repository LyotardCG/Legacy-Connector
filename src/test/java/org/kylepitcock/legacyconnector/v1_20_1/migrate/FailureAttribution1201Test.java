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

    @Test
    void noTranslatedModOnTheStackBlamesNobody() {
        // frames of this test run on the app class loader, not FML's TRANSFORMER: no mod is named (a native mod is not either, see ModOwners1201)
        assertNull(ModOwners1201.of(new NullPointerException()));
    }
}
