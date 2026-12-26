package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * A vanilla feature that throws from a hosted mod's hook (Blue Skies' snow hook calling Structure Gel inside vanilla's snow feature) is charged to
 * that mod and places nothing, instead of failing the chunk (under C2ME the chunk then never completes and the server waits for it forever).
 */
class LegacyFeatureGuardAttributionTest {
    private static StackTraceElement frame(String module, String cls) {
        return new StackTraceElement(null, module, null, cls, "m", "F.java", 1);
    }

    @Test
    void theFirstFrameOfAHostedModThroughTheCausesNamesTheMod() {
        RuntimeException cause = new RuntimeException("missing method");
        cause.setStackTrace(new StackTraceElement[] {frame("legacyconnector", "a.Soft"), frame("structure_gel", "b.Helper"), frame("blue_skies", "c.Hooks")});
        RuntimeException top = new RuntimeException("Feature placement", cause);
        top.setStackTrace(new StackTraceElement[] {frame("minecraft", "d.Feature")});
        assertEquals("structure_gel", LegacyFeatureGuard.legacyModIn(top, Set.of("structure_gel", "blue_skies")::contains));
    }

    @Test
    void theLayersOwnCodeInsideAFeatureIsNamedAndBelowItIsNot() {
        StackTraceElement placing = frame("minecraft", "net.minecraft.world.level.levelgen.feature.ConfiguredFeature");
        RuntimeException inside = new RuntimeException("an ore's target");
        inside.setStackTrace(new StackTraceElement[] {frame("legacyconnector", "a.Target"), frame("minecraft", "d.OreFeature"), placing});
        assertEquals("legacyconnector", LegacyFeatureGuard.layerIn(inside));
        RuntimeException below = new RuntimeException("vanilla bug");
        below.setStackTrace(new StackTraceElement[] {frame("minecraft", "d.OreFeature"), placing, frame("legacyconnector", "a.Generator")});
        assertNull(LegacyFeatureGuard.layerIn(below));
    }

    @Test
    void aFailureWithNoHostedModFrameIsNotTheLayersToSwallow() {
        RuntimeException e = new RuntimeException("vanilla bug");
        e.setStackTrace(new StackTraceElement[] {frame("minecraft", "d.Feature"), frame(null, "e.Unnamed")});
        assertNull(LegacyFeatureGuard.legacyModIn(e, Set.of("structure_gel")::contains));
    }
}
