package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * Implemented by a mod class that overrides 1.20.1's {@code EditBox.tick()} (forward/1.20.1/mc-bridges.tsv). 1.21.1's edit box has no tick (the cursor
 * blinks by the clock), so a screen's {@code box.tick()} call goes to {@code ClientCompat.editBoxTick}, which runs the override.
 */
public interface LegacyTickingEditBox {
    void tick();
}
