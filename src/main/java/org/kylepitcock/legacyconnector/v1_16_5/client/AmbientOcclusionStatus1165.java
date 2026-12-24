package org.kylepitcock.legacyconnector.v1_16_5.client;

/**
 * Minecraft 1.16's {@code AmbientOcclusionStatus}, the type of {@code options.ambientOcclusion} (off, minimum, maximum). 1.19 made the option a
 * boolean; {@link Options1165#ambientOcclusion} reads "on" as {@link #MAX} (the default), and writing {@link #MIN} or {@link #MAX} turns it on. 1.16
 * already rendered both levels alike.
 */
public enum AmbientOcclusionStatus1165 {
    OFF(0, "options.ao.off"),
    MIN(1, "options.ao.min"),
    MAX(2, "options.ao.max");

    private static final AmbientOcclusionStatus1165[] BY_ID = values();
    private final int id;
    private final String key;

    AmbientOcclusionStatus1165(int id, String key) {
        this.id = id;
        this.key = key;
    }

    public int getId() {
        return id;
    }

    public String getKey() {
        return key;
    }

    public static AmbientOcclusionStatus1165 byId(int id) {
        return BY_ID[Math.floorMod(id, BY_ID.length)];
    }
}
