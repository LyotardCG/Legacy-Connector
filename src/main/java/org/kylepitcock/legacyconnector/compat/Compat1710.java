package org.kylepitcock.legacyconnector.compat;

import org.kylepitcock.legacyconnector.compat.tinkers.FoundryTinkers1710;

/** Registration points for the narrowly scoped 1.7.10 native-mod adapters (each one labelled and keyed by mod id in its own class). */
public final class Compat1710 {
    private Compat1710() {}

    /** Run before the ore dictionary tags and recipes are generated. */
    public static void beforeRecipes() {
        org.kylepitcock.legacyconnector.compat.mods.redpower.RedPowerOreNames.register();
        org.kylepitcock.legacyconnector.compat.mods.redpower.RedPowerCopper.register();
    }

    /** Before the 1.7.10 mods' preInit (the native registries are complete). */
    public static void beforePreInit() {
        org.kylepitcock.legacyconnector.compat.tinkers.TinkersStatics1710.fill();
    }

    public static void register() {
        FoundryTinkers1710.register();
        org.kylepitcock.legacyconnector.compat.enderio.EnderIO1710On1122.register(); // declared bridge: a hosted 1.12.2 EnderIO answers 1.7.10 add-ons
        org.kylepitcock.legacyconnector.compat.invtweaks.InvTweaksContainers.register(); // members its coremod adds to vanilla containers
        org.kylepitcock.legacyconnector.compat.betterquesting.QuestBookBridge.register();
        org.kylepitcock.legacyconnector.compat.hqm.HqmBridge.register();
        org.kylepitcock.legacyconnector.compat.rple.LightColors.register(); // RPLE block light colors for Colorful Lighting
    }
}
