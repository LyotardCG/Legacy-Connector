package org.kylepitcock.legacyconnector.compat;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.kylepitcock.legacyconnector.compat.forestry.ApiaristArmor;
import org.kylepitcock.legacyconnector.compat.forestry.Backpacks;
import org.kylepitcock.legacyconnector.compat.forestry.ForestryBridge;
import org.kylepitcock.legacyconnector.compat.forestry.ForestryRecipes;
import org.kylepitcock.legacyconnector.compat.forestry.genetics.SpeciesData;
import org.kylepitcock.legacyconnector.core.pack.GeneratedPack;

/**
 * Wiring of the library bridges that live under compat/ (a legacy library's API on its modern replacement): their generated pack parts,
 * capabilities and client hooks. Called once from the mod constructor; each bridge checks itself whether it runs.
 */
public final class LibraryCompat {
    private LibraryCompat() {}

    public static void init(IEventBus modBus) {
        // Forestry 4.x API on Forestry CE: species, genera, lang, fuels and backpack models; mutations and machine recipes in the recipe pack.
        // Its classes link against Forestry CE's API, so they are only touched when Forestry CE is installed (NoClassDefFoundError otherwise).
        if (forestryInstalled()) {
            try {
                Forestry.init(modBus);
            } catch (LinkageError e) { // an optional bridge must never stop the layer itself from being constructed
                org.slf4j.LoggerFactory.getLogger("LegacyConnector").warn("Forestry bridge not started: {}", e.toString());
            }
        }
    }

    private static boolean forestryInstalled() {
        try {
            // the MODERN Forestry, not the legacy one: a translated Forestry 4.x has the same mod id, and its presence alone made the
            // bridge classes load against an API that is not there (NoClassDefFoundError in the mod constructor, every pack with legacy
            // Forestry and no modern Forestry)
            return org.kylepitcock.legacyconnector.core.NativeMods.isLoaded("forestry");
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static final class Forestry {
        static void init(IEventBus modBus) {
            GeneratedPack.addContributor(SpeciesData.DATA);
            GeneratedPack.addContributor(ForestryRecipes.FUEL_DATA);
            GeneratedPack.addContributor(Backpacks.ASSETS);
            GeneratedPack.addRecipeContributor(SpeciesData.MUTATIONS);
            GeneratedPack.addRecipeContributor(ForestryRecipes.RECIPE_DATA);
            modBus.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false, net.minecraftforge.capabilities.RegisterCapabilitiesEvent.class, e -> {
                if (ForestryBridge.active()) ApiaristArmor.registerCapabilities(e);
            });
            if (FMLEnvironment.dist.isClient()) Client.init(modBus);
        }
    }

    private static final class Client {
        static void init(IEventBus modBus) {
            modBus.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false, net.minecraftforge.client.event.RegisterColorHandlersEvent.Item.class, Backpacks::registerItemColors);
        }
    }
}
