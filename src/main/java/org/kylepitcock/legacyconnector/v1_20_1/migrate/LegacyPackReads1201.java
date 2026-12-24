package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import org.kylepitcock.legacyconnector.mixinplugin.LegacyHookTargets;

/**
 * Which of the zip pack's put-back legacy read points ({@code FilePackResourcesLegacy1201Mixin}) a translated mixin hooks: {@code getResource(String)},
 * {@code hasResource(String)}, 1.16-1.18's {@code getResources(type, namespace, path, maxDepth, filter)} or 1.19's
 * {@code getResources(type, namespace, path, filter)}. Only when one is hooked does 1.21.1 read zip packs through them. The hooks are recorded while
 * Mixin prepares the class, before any pack is read, so the answers are taken once.
 */
public final class LegacyPackReads1201 {
    private static final String OWNER = "net/minecraft/server/packs/FilePackResources";
    private static final String DEPTH_LISTING =
            "(Lnet/minecraft/server/packs/PackType;Ljava/lang/String;Ljava/lang/String;ILjava/util/function/Predicate;)Ljava/util/Collection;";
    private static final String LOCATION_LISTING =
            "(Lnet/minecraft/server/packs/PackType;Ljava/lang/String;Ljava/lang/String;Ljava/util/function/Predicate;)Ljava/util/Collection;";
    private static volatile Boolean reads, depthListing, locationListing;

    private LegacyPackReads1201() {}

    /** Any of the read points is hooked: 1.21.1's reads and listing of zip packs go through them. */
    public static boolean hooked() {
        return reads() || depthListingHooked() || locationListingHooked();
    }

    /** 1.16-1.18's listing shape is hooked: a listing goes through it. */
    public static boolean depthListingHooked() {
        Boolean h = depthListing;
        if (h == null) depthListing = h = LegacyHookTargets.hooked(OWNER, "getResources", DEPTH_LISTING);
        return h;
    }

    /** 1.19's listing shape is hooked: a listing goes through it (also when only the reads are hooked). */
    public static boolean locationListingHooked() {
        Boolean h = locationListing;
        if (h == null) locationListing = h = LegacyHookTargets.hooked(OWNER, "getResources", LOCATION_LISTING);
        return h;
    }

    private static boolean reads() {
        Boolean h = reads;
        if (h == null) {
            reads = h = LegacyHookTargets.hooked(OWNER, "getResource", "(Ljava/lang/String;)Ljava/io/InputStream;")
                    || LegacyHookTargets.hooked(OWNER, "hasResource", "(Ljava/lang/String;)Z");
        }
        return h;
    }

    /** Tests: sets every answer (null asks the hooks again). */
    static void set(Boolean value) {
        reads = value;
        depthListing = value;
        locationListing = value;
    }
}
