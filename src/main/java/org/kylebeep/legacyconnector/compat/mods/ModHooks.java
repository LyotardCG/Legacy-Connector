package org.kylebeep.legacyconnector.compat.mods;

/** Installs the per-mod compat that listens to game events itself, so the core names no mod. */
public final class ModHooks {
    private ModHooks() {}

    public static void install() {
        org.kylebeep.legacyconnector.compat.mods.chromaticraft.RenderTileReset.install();
        org.kylebeep.legacyconnector.compat.mods.betterstrongholds.StrongholdLocating.install();
        org.kylebeep.legacyconnector.compat.mods.midnight.LadderSteps.install();
        org.kylebeep.legacyconnector.compat.mods.thaumcraft.Tc4ObjectTags.install();
    }
}
