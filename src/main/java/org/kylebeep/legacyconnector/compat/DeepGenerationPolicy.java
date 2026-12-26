package org.kylebeep.legacyconnector.compat;

/** Compatibility policies for callbacks whose effects cannot be replayed as deep ores. */
public final class DeepGenerationPolicy {
    private DeepGenerationPolicy() {}

    public static boolean permitsShiftedPass(Object generator) {
        return org.kylebeep.legacyconnector.compat.mods.thaumcraft.DeepAuraFinalizer.permitsShiftedPass(generator)
                && org.kylebeep.legacyconnector.compat.mods.dimdoors.DeepGatewayGeneration.permitsShiftedPass(generator)
                && org.kylebeep.legacyconnector.compat.mods.reccomplex.DeepPopulationSanity.permitsShiftedPass(generator);
    }
}
