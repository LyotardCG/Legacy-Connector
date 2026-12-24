package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;

/** Forge 36's {@code net.minecraftforge.fml.loading.LogMarkers} (FML 4 dropped the class): the log markers mods log with. */
public final class LogMarkers1165 {
    private LogMarkers1165() {}

    public static final Marker CORE = MarkerManager.getMarker("CORE");
    public static final Marker LOADING = MarkerManager.getMarker("LOADING");
    public static final Marker SCAN = MarkerManager.getMarker("SCAN");
    public static final Marker SPLASH = MarkerManager.getMarker("SPLASH");
    public static final Marker FORGEMOD = MarkerManager.getMarker("FORGEMOD");
}
