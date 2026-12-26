package org.kylebeep.legacyconnector.compat.mods.midnight;

import org.kylebeep.legacyconnector.v1_15_2.migrate.OldLadders1152;
import org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime;

/**
 * The Midnight 1.14.4: its coremod patch "LadderNoises" looks for the comparison with {@code Blocks.LADDER} in {@code Entity.move} and has every block whose
 * {@code isLadder} answers true pass it (its {@code LadderNoiseModifier}). 1.21.1 has no such comparison, so the patch is skipped and its effect made here.
 */
public final class LadderSteps {
    private LadderSteps() {}

    public static void install() {
        if (Forge1201Runtime.sourceVersion("midnight").equals("1.14.4")) OldLadders1152.everyLadderSteps = true;
    }
}
