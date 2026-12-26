package legacyconnector.v1_7_10.cpw.mods.fml.common;

import legacyconnector.v1_7_10.cpw.mods.fml.common.versioning.VersionParser;
import legacyconnector.v1_7_10.cpw.mods.fml.common.versioning.VersionRange;

/** Minecraft itself as an entry of the mod list (mods read the game version from it: BuildCraft, Forestry). */
public class MinecraftDummyContainer extends DummyModContainer {
    private final VersionRange staticRange;

    public MinecraftDummyContainer(String actualMCVersion) {
        super(mcc$metadata(actualMCVersion));
        staticRange = VersionParser.parseRange("[" + actualMCVersion + "]");
        mcc$source = new java.io.File("minecraft.jar");
    }

    private static ModMetadata mcc$metadata(String version) {
        ModMetadata md = new ModMetadata();
        md.modId = "Minecraft";
        md.name = "Minecraft";
        md.version = version;
        return md;
    }

    public VersionRange getStaticVersionRange() {
        return staticRange;
    }

    private static final java.util.Map<String, MinecraftDummyContainer> MCC$OF = new java.util.concurrent.ConcurrentHashMap<>();

    /** Minecraft as a mod of an older version, hosted on this shim, was given it (the loader puts the mod's version at the call); the same object each time. */
    public static MinecraftDummyContainer mcc$of(String version) {
        return MCC$OF.computeIfAbsent(version, MinecraftDummyContainer::new);
    }
}
