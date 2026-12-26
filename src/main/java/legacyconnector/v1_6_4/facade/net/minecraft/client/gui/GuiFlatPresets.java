package legacyconnector.v1_6_4.facade.net.minecraft.client.gui;

import java.util.List;
import legacyconnector.v1_6_4.net.minecraft.util.Ids;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.gen.FlatLayerInfo;

/** Facade of the 1.7.10 shim's {@code GuiFlatPresets} for 1.4.7 to 1.6.4 mods: the item shown is given by its id. See {@code Hierarchy.facadeOf}. */
public final class GuiFlatPresets {
    private GuiFlatPresets() {}

    public static void addPresetNoFeatures(String name, int iconId, BiomeGenBase biome, FlatLayerInfo... layers) {
        addPreset(name, iconId, biome, null, layers);
    }

    public static void addPreset(String name, int iconId, BiomeGenBase biome, List features, FlatLayerInfo... layers) {
        legacyconnector.v1_7_10.net.minecraft.client.gui.GuiFlatPresets.func_146421_a(name, Ids.item(iconId), biome, features, layers);
    }
}
