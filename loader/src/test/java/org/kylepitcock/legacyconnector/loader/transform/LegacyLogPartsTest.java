package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.filter.CompositeFilter;
import org.apache.logging.log4j.core.filter.ThresholdFilter;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** A log filter compiled against log4j 2.0-beta9's {@code Filter} (no life cycle methods) is found and removed. */
class LegacyLogPartsTest {
    /** A concrete class that says it implements today's {@code Filter} and has none of its methods, as a 1.7.10 mod's does. */
    private static Filter legacyFilter() throws Exception {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "legacytest/EventFilter", null, "java/lang/Object",
                new String[] {"org/apache/logging/log4j/core/Filter"});
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(1, 1);
        mv.visitEnd();
        cw.visitEnd();
        byte[] bytes = cw.toByteArray();
        Class<?> c = new ClassLoader(LegacyLogPartsTest.class.getClassLoader()) {
            Class<?> define() {
                return defineClass("legacytest.EventFilter", bytes, 0, bytes.length);
            }
        }.define();
        return (Filter) c.getConstructor().newInstance();
    }

    @Test
    void recognisesAFilterWithoutLifeCycleMethods() throws Exception {
        assertTrue(LegacyLogParts.incomplete(legacyFilter().getClass(), Filter.class));
        assertFalse(LegacyLogParts.incomplete(ThresholdFilter.class, Filter.class));
        assertFalse(LegacyLogParts.incomplete(String.class, Filter.class));
    }

    @Test
    void removesItFromTheRootLoggerAndKeepsTheOthers() throws Exception {
        LoggerContext ctx = (LoggerContext) LogManager.getContext(false);
        LoggerConfig root = ctx.getConfiguration().getRootLogger();
        Filter before = root.getFilter();
        Filter keep = ThresholdFilter.createFilter(Level.TRACE, Filter.Result.NEUTRAL, Filter.Result.NEUTRAL);
        Filter legacy = legacyFilter();
        try {
            root.addFilter(keep);
            root.addFilter(legacy);
            assertTrue(LegacyLogParts.sweep() >= 1);
            Filter now = root.getFilter();
            if (now instanceof CompositeFilter c) {
                for (Filter f : c.getFiltersArray()) assertFalse(f == legacy);
                boolean kept = false;
                for (Filter f : c.getFiltersArray()) kept |= f == keep;
                assertTrue(kept);
            } else {
                assertSame(keep, now);
            }
            assertEquals(0, LegacyLogParts.sweep());
        } finally {
            root.removeFilter(keep);
            root.removeFilter(legacy);
        }
        if (before == null) assertNull(root.getFilter());
    }

    @Test
    void aLoneLegacyFilterLeavesNoFilter() throws Exception {
        LoggerContext ctx = (LoggerContext) LogManager.getContext(false);
        LoggerConfig root = ctx.getConfiguration().getRootLogger();
        org.junit.jupiter.api.Assumptions.assumeTrue(root.getFilter() == null);
        Filter legacy = legacyFilter();
        root.addFilter(legacy);
        assertEquals(1, LegacyLogParts.sweep());
        assertNull(root.getFilter());
        ctx.reconfigure(); // what NeoForge does before the game starts: stops the old configuration and its filters
    }
}
