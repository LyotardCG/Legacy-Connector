package org.kylepitcock.legacyconnector.v1_18_2.client;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/**
 * Forge 1.18.2's {@code ModelRegistryEvent}, posted when a model reload starts, before models are read (with NeoForge's
 * {@code ModelEvent.RegisterGeometryLoaders}, by {@link Client1182}): mods add their extra models there ({@code ForgeModelBakery.addSpecialModel},
 * handed to NeoForge in {@code RegisterAdditional}) and register model loaders ({@code ModelLoaderRegistry1182}).
 */
public class ModelRegistry1182 extends Event implements IModBusEvent {
    public ModelRegistry1182() {}
}
