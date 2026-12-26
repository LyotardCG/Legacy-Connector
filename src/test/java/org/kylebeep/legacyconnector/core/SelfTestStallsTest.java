package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SelfTestStallsTest {
    private static StackTraceElement frame(String module, String cls, String method) {
        return new StackTraceElement("TRANSFORMER", module, "1", cls, method, "X.java", 1);
    }

    private static final StackTraceElement MAP = frame("java.base", "java.util.HashMap", "get");
    private static final StackTraceElement LEVEL = frame("minecraft", "net.minecraft.world.level.Level", "getBlockState");
    private static final StackTraceElement SHIM = frame("legacyconnector", "legacyconnector.v1_7_10.net.minecraft.world.World", "getBlock");
    private static final StackTraceElement BLAST = frame("sometnt", "tnt.Blast", "explode");
    private static final StackTraceElement ENTITY = frame("sometnt", "tnt.EntityPrimed", "onUpdate");

    @Test
    void theModsFrameNearestTheTopIsNamed() {
        assertEquals("sometnt/tnt.Blast.explode", SelfTestStalls.ticker(new StackTraceElement[] {MAP, LEVEL, SHIM, BLAST, ENTITY, LEVEL}));
        assertEquals("net.minecraft.world.level.Level.getBlockState", SelfTestStalls.ticker(new StackTraceElement[] {MAP, LEVEL}));
        assertEquals("java", SelfTestStalls.ticker(new StackTraceElement[] {MAP}));
    }

    @Test
    void sharesAreOrdered() {
        var s = new SelfTestStalls.Samples();
        for (int i = 0; i < 3; i++) s.add(new StackTraceElement[] {BLAST});
        s.add(new StackTraceElement[] {MAP, LEVEL});
        s.add(new StackTraceElement[0]); // a thread that has ended
        assertEquals("sometnt/tnt.Blast.explode 75%, net.minecraft.world.level.Level.getBlockState 25% (4 samples)", s.summary(8));
        assertEquals("sometnt/tnt.Blast.explode 75% (4 samples)", s.summary(1));
    }

    @Test
    void fewerThanFiveTicksASecondAreSlow() {
        assertTrue(SelfTestStalls.slow(49, 10_000_000_000L));
        assertFalse(SelfTestStalls.slow(50, 10_000_000_000L));
    }

    @Test
    void emptyDimensionsAreNamed() {
        var s = new DimensionTestSummary();
        assertTrue(s.nothing());
        s.tested("a:land", 500, null);
        s.tested("a:void", 0, null);
        s.tested("a:broken", 0, "no level");
        s.placeholder("b:type");
        assertEquals("1 of 3 mod dimensions generated, 1 void by the mod's own generator [a:void], 1 EMPTY [a:broken (no level)]; "
                + "not tested, a provider type without a dimension: [b:type]", s.line());
    }
}
