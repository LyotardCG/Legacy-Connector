package org.kylepitcock.legacyconnector.v1_16_5.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.world.level.levelgen.WorldGenSettings;

/**
 * Forward stage A1: 1.16's {@code WorldPreset.PresetEditor}, the "Customize" screen of a world type, made from the create-world screen and the world
 * settings. Mods give one per Forge world type ({@code ForgeWorldTypeScreens.registerFactory}). 1.19 replaced it with {@code PresetEditor}, which edits a
 * world creation context and is keyed by a data world preset; Forge 36 world types are kept but not offered ({@code ForgeWorldType1165}), so a 1.16
 * editor links but is never opened.
 */
@FunctionalInterface
public interface PresetEditor1165 {
    /** 1.16's {@code createEditScreen(createWorldScreen, settings)}. */
    Screen createEditScreen(CreateWorldScreen screen, WorldGenSettings settings);
}
