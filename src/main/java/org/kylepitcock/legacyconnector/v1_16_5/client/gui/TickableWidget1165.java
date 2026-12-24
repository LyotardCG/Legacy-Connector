package org.kylepitcock.legacyconnector.v1_16_5.client.gui;

/**
 * Minecraft 1.16's {@code TickableWidget} (removed in 1.17): a screen child ticked by its screen. Forward stage A1 renames the interface here, so
 * mods' text fields and config screens that implement it, or tick their children that do, keep linking; 1.21.1 screens tick nothing of it
 * themselves, as 1.17 screens did not, so only a mod's own ticking calls it.
 */
public interface TickableWidget1165 {
    void tick();
}
