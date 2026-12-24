package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * Mod metadata rows of the forward tables (NeoForge's {@code neoforgespi} types). Mods read their metadata early: Armourer's Workshop asks its own
 * version from its mixin config plugin, while Mixin prepares its configs. So this class names no game class: loading one there is re-entrant and
 * loads mixin targets too early (Iris's {@code MixinItem} then stopped the game). {@code JavaRowHelpersNoGameClassesTest} keeps it that way.
 */
public final class ModInfo1201 {
    private ModInfo1201() {}

    /**
     * {@code IModInfo.getVersion()} called by a legacy mod: the version the mod declared. NeoForge refuses a version that does not start with a digit
     * ({@code "v1.10.1"}), so the loader wrote a valid one and kept the declared one under {@code legacyConnectorVersion} in the same {@code [[mods]]}
     * entry; Forge 36 to 47 parsed the declared one (a version that is not numeric is all qualifier), and mods read it back
     * ({@code getVersion().getQualifier()}).
     */
    public static org.apache.maven.artifact.versioning.ArtifactVersion modVersion(net.neoforged.neoforgespi.language.IModInfo info) {
        try {
            var file = info.getOwningFile();
            if (file != null) {
                for (var mod : file.getConfig().getConfigList("mods")) {
                    if (!info.getModId().equals(mod.<String>getConfigElement("modId").orElse(null))) continue;
                    var declared = mod.<String>getConfigElement("legacyConnectorVersion");
                    if (declared.isPresent()) return new org.apache.maven.artifact.versioning.DefaultArtifactVersion(declared.get());
                }
            }
        } catch (RuntimeException e) {
            // a mod file without a readable config: the version NeoForge has
        }
        return info.getVersion();
    }

    /**
     * Forge's {@code IModInfo.ModVersion.isMandatory()} (a required dependency): NeoForge 1.21.1 gives a dependency a type instead
     * ({@code getType()}: required, optional, incompatible, discouraged), and only a required one is what Forge called mandatory. Mods ask it of any
     * mod's dependencies, native ones included, from mixin config plugins.
     */
    public static boolean isMandatory(net.neoforged.neoforgespi.language.IModInfo.ModVersion dependency) {
        return dependency.getType() == net.neoforged.neoforgespi.language.IModInfo.DependencyType.REQUIRED;
    }

    /**
     * {@code ModFileScanData.getTargets()} (Forge 1.20.1: the file's mod ids to their language loaders): 1.21.1 has no such map. Callers ask whether a
     * file holds a mod ({@code getTargets().get(modId) != null}, Titanium's annotation scan), so the answer maps each mod id of the file to its mod info.
     */
    public static java.util.Map<String, Object> scanTargets(net.neoforged.neoforgespi.language.ModFileScanData data) {
        java.util.Map<String, Object> targets = new java.util.LinkedHashMap<>();
        if (data == null) return targets;
        for (net.neoforged.neoforgespi.language.IModFileInfo file : data.getIModInfoData())
            for (net.neoforged.neoforgespi.language.IModInfo mod : file.getMods()) targets.put(mod.getModId(), mod);
        return targets;
    }
}
