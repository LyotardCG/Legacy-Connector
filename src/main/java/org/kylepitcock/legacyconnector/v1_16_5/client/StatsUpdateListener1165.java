package org.kylepitcock.legacyconnector.v1_16_5.client;

/**
 * Stand-in for 1.16.5's {@code StatsUpdateListener} (removed in 1.20.2, when only the statistics screen was told). A legacy screen that
 * implements it hears every statistics packet again: {@code ClientPacketListenerStats1165Mixin} calls {@link #onStatsUpdated()} on the open
 * screen after the game stored the new values.
 */
public interface StatsUpdateListener1165 {
    /** The spinner 1.16.5 showed while statistics load. */
    String[] LOADING_SYMBOLS = {"oooooo", "Oooooo", "oOoooo", "ooOooo", "oooOoo", "ooooOo", "oooooO"};

    void onStatsUpdated();
}
