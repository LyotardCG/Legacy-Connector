package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** String constants are taken as class names only when they read as one (log text such as "[Mod] ..." crashed the translation). */
class CrossVersionClassNameTest {
    @Test
    void classNames() {
        assertTrue(CrossVersionCalls.isClassName("thaumcraft.common.lib.events.EssentiaHandler"));
        assertTrue(CrossVersionCalls.isClassName("a.b.C$Inner"));
        assertTrue(CrossVersionCalls.isClassName("net.minecraft.src.$x_1"));
    }

    @Test
    void textIsNotAClassName() {
        assertFalse(CrossVersionCalls.isClassName("[Thaumcraft API] Could not invoke thaumcraft/common/lib/events/EssentiaHandler method drainEssentia"));
        assertFalse(CrossVersionCalls.isClassName("[1.7.10]"));
        assertFalse(CrossVersionCalls.isClassName("[Handlers] %s threw an error on load, skipping..."));
        assertFalse(CrossVersionCalls.isClassName("version 1.2"));
        assertFalse(CrossVersionCalls.isClassName("a..b"));
        assertFalse(CrossVersionCalls.isClassName(".a.b"));
        assertFalse(CrossVersionCalls.isClassName("a.b."));
        assertFalse(CrossVersionCalls.isClassName("1.7.10"));
        assertFalse(CrossVersionCalls.isClassName("noDots"));
    }
}
