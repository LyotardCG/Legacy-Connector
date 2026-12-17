package org.kylepitcock.legacyconnector.v1_18_2.world;

/**
 * Forge 1.18.2's {@code ForgeWorldPreset}, the entry type of Forge's world type registry ({@code forge:world_types}). 1.19 made world presets data
 * driven and Forge dropped the class; Forge 40 still posted a {@code RegistryEvent.Register<ForgeWorldPreset>}, as the last registry event, and libraries
 * compare the event's type with this class to run work after every registry had its event (Architectury's vanilla registry post step).
 * {@link org.kylepitcock.legacyconnector.v1_18_2.Registry1182#afterRegisterEvents} posts that event with an empty registry of its own: a world type a mod
 * registers there is reported and not offered (1.21.1 world presets are data pack entries).
 */
public class ForgeWorldPreset1182 {
    public ForgeWorldPreset1182() {}
}
