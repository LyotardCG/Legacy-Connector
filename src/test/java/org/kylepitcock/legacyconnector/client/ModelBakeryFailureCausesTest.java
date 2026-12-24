package org.kylepitcock.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A model library's wrapped bake failure: its innermost cause is logged once, a bare failure is left to the game's own line. */
class ModelBakeryFailureCausesTest {
    @Test
    void theInnermostCauseIsLoggedOncePerDistinctCause() {
        IllegalStateException inner = new IllegalStateException("texture holder unbound (test " + System.nanoTime() + ")");
        RuntimeException wrapped = new RuntimeException("Encountered an exception while baking block model", new RuntimeException("middle", inner));
        assertSame(inner, ModelBakeryFailureCauses.root(wrapped));
        assertTrue(ModelBakeryFailureCauses.report("a:model#", wrapped));
        assertFalse(ModelBakeryFailureCauses.report("a:other_model#", wrapped), "the same cause for another model is not logged again");
        assertFalse(ModelBakeryFailureCauses.report("a:model#", new RuntimeException("no cause")), "nothing under it: the game's line says it all");
    }

    @Test
    void aLoopingCauseChainEnds() {
        RuntimeException a = new RuntimeException("a");
        RuntimeException b = new RuntimeException("b", a);
        a.initCause(b);
        ModelBakeryFailureCauses.root(a); // returns at all
    }
}
