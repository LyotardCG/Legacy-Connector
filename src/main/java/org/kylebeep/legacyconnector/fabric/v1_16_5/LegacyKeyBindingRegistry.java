package org.kylebeep.legacyconnector.fabric.v1_16_5;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

/** Fabric API 1.16.5's {@code KeyBindingRegistry}; {@code KeyBindingHelper} does the same, and lists a new category by itself. */
public interface LegacyKeyBindingRegistry {
    LegacyKeyBindingRegistry INSTANCE = new LegacyKeyBindingRegistry() {};

    default boolean addCategory(String category) {
        return true;
    }

    default boolean register(LegacyKeyBinding binding) {
        KeyBindingHelper.registerKeyBinding(binding);
        return true;
    }
}
