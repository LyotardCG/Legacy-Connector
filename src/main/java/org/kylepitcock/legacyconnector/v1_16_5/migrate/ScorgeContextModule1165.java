package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import legacyconnector.v1_20_1.net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Scorge's {@code ScorgeModLoadingContext$}, the Scala companion object Scala callers reach the context through ({@code ScorgeModLoadingContext$.MODULE$.get()}).
 * Scorge mods are hosted by NeoForge's Java loader (loader ScorgeEntries1201), so the context is the layer's FMLJavaModLoadingContext, to which
 * forward/1.16.5/forge-classes.tsv renames {@code ScorgeModLoadingContext} itself: {@code getModEventBus()} is the bus of the mod being constructed.
 */
public final class ScorgeContextModule1165 {
    public static final ScorgeContextModule1165 MODULE$ = new ScorgeContextModule1165();

    private ScorgeContextModule1165() {}

    public FMLJavaModLoadingContext get() {
        return FMLJavaModLoadingContext.get();
    }
}
