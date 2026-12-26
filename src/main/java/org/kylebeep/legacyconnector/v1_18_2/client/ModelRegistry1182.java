package org.kylebeep.legacyconnector.v1_18_2.client;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/**
 * Forge 1.18.2's {@code ModelRegistryEvent}, posted when a model reload starts, before models are read (with NeoForge's
 * {@code ModelEvent.RegisterGeometryLoaders}, by {@link Client1182}): mods add their extra models there ({@code ForgeModelBakery.addSpecialModel},
 * handed to NeoForge in {@code RegisterAdditional}) and register model loaders ({@code ModelLoaderRegistry1182}).
 */
public class ModelRegistry1182 extends Event implements IModBusEvent {
    private static boolean posted;

    public ModelRegistry1182() {}

    /**
     * The mods this model reload posts the event to: every one the first time, none after that. Forge 1.16.5 to 1.18.2 posted it once per game
     * ({@code ModelLoaderRegistry.onModelLoadingStart}, {@code registryFrozen}); what mods registered in it stays, here as there, for every later reload.
     * Mods of 1.13.2 to 1.15.2 get it at every reload, as before: their Forge was not read.
     */
    static synchronized java.util.List<String> due(java.util.Collection<String> modIds) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String id : modIds) if (!posted || beforeFreeze(org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime.sourceVersion(id))) out.add(id);
        posted = true;
        return out;
    }

    static boolean beforeFreeze(String source) {
        return "1.13.2".equals(source) || "1.14.4".equals(source) || "1.15.2".equals(source);
    }
}
