package org.kylebeep.legacyconnector.compat;

/** Compatibility policies for callbacks whose effects cannot be replayed as deep ores. */
public final class DeepGenerationPolicy {
    private DeepGenerationPolicy() {}

    public static boolean permitsShiftedPass(Object generator) {
        return !org.kylebeep.legacyconnector.core.worldgen.OneTimeFlags.has(generator.getClass())
                && org.kylebeep.legacyconnector.compat.mods.thaumcraft.DeepAuraFinalizer.permitsShiftedPass(generator)
                && org.kylebeep.legacyconnector.compat.mods.dimdoors.DeepGatewayGeneration.permitsShiftedPass(generator)
                && org.kylebeep.legacyconnector.compat.mods.reccomplex.DeepPopulationSanity.permitsShiftedPass(generator);
    }

    /** Whether a mod's ores move down as one piece instead of being spread over several heights ({@code OreSpread}); the config can name more. */
    public static boolean movesOresAsOnePiece(String modId) {
        return org.kylebeep.legacyconnector.compat.mods.customoregen.ConfiguredVeins.madeBy(modId);
    }
}
