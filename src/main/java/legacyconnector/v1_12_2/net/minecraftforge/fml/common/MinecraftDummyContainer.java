package legacyconnector.v1_12_2.net.minecraftforge.fml.common;

/** The mod container of Minecraft itself (id "minecraft"). */
public class MinecraftDummyContainer extends DummyModContainer {
    private final legacyconnector.v1_12_2.net.minecraftforge.fml.common.versioning.VersionRange staticRange;

    public MinecraftDummyContainer(String actualMCVersion) {
        super(mcc$metadata(actualMCVersion));
        staticRange = legacyconnector.v1_12_2.net.minecraftforge.fml.common.versioning.VersionParser.parseRange("[" + actualMCVersion + "]");
    }

    private static ModMetadata mcc$metadata(String version) {
        ModMetadata md = new ModMetadata();
        md.modId = "minecraft";
        md.name = "Minecraft";
        md.version = version;
        return md;
    }

    /** Version ranges of Minecraft that mods declared they accept ("[1.12,1.12.2]" ...): this one is the container's version alone. */
    public legacyconnector.v1_12_2.net.minecraftforge.fml.common.versioning.VersionRange getStaticVersionRange() {
        return staticRange;
    }

    private static final java.util.Map<String, MinecraftDummyContainer> MCC$OF = new java.util.concurrent.ConcurrentHashMap<>();

    /** Minecraft as a mod of an older version, hosted on this shim, was given it (the loader puts the mod's version at the call); the same object each time. */
    public static MinecraftDummyContainer mcc$of(String version) {
        return MCC$OF.computeIfAbsent(version, MinecraftDummyContainer::new);
    }
}
