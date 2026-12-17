package org.kylepitcock.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** What a failed supplier built is an orphan; what a successful one built is not, unless an enclosing supplier fails. */
class StandInOrphans1201Test {
    @Test
    void onlyAFailedSupplierLeavesOrphans() {
        Object kept = new Object(), halfBuilt = new Object(), outside = new Object();
        List<Object> outer = StandInOrphans1201.begin();
        StandInOrphans1201.noteHolder(kept);
        StandInOrphans1201.end(outer, false);
        outer = StandInOrphans1201.begin();
        StandInOrphans1201.noteHolder(halfBuilt);
        StandInOrphans1201.end(outer, true);
        StandInOrphans1201.noteHolder(outside);
        assertFalse(StandInOrphans1201.orphan(kept));
        assertTrue(StandInOrphans1201.orphan(halfBuilt));
        assertFalse(StandInOrphans1201.orphan(outside));
    }

    @Test
    void aFailingOuterSupplierOrphansWhatItsInnerOnesBuilt() {
        Object inner = new Object();
        List<Object> outer = StandInOrphans1201.begin();
        List<Object> nested = StandInOrphans1201.begin();
        StandInOrphans1201.noteHolder(inner);
        StandInOrphans1201.end(nested, false);
        assertFalse(StandInOrphans1201.orphan(inner));
        StandInOrphans1201.end(outer, true);
        assertTrue(StandInOrphans1201.orphan(inner));
    }

    @Test
    void objectsOfAFailedModAreItsOrphans() {
        Object failedOne = new Object(), healthyOne = new Object(), unknown = new Object();
        StandInOrphans1201.noteOwner(failedOne, "brokenmod");
        StandInOrphans1201.noteOwner(healthyOne, "finemod");
        java.util.Set<String> failed = java.util.Set.of("brokenmod");
        assertTrue(StandInOrphans1201.ofFailedMod(failedOne, failed));
        assertFalse(StandInOrphans1201.ofFailedMod(healthyOne, failed));
        assertFalse(StandInOrphans1201.ofFailedMod(unknown, failed));
    }
}
