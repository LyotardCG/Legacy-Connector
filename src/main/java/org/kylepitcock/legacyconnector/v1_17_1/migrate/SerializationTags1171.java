package org.kylepitcock.legacyconnector.v1_17_1.migrate;

/** Minecraft 1.17's {@code SerializationTags}: the global tag container, here the host registries ({@link TagContainer1171}). */
public final class SerializationTags1171 {
    private SerializationTags1171() {
    }

    public static TagContainer1171 getInstance() {
        return TagContainer1171.HOST;
    }

    /** 1.17 swapped the global container on reload; the host keeps its registries' tags current itself. */
    public static void bind(TagContainer1171 container) {
    }
}
