package legacyconnector.v1_7_10.net.minecraft.client.gui;

import java.util.Arrays;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.gen.FlatLayerInfo;
import org.kylebeep.legacyconnector.v1_7_10.bridge.FlatPresets1710;

/**
 * 1.7.10's list of superflat presets. Mods add their own through the private methods they opened; each becomes a preset of the modern game's list
 * ({@code FlatPresets1710}), whose screen is the one the player sees.
 */
public class GuiFlatPresets extends GuiScreen {
    /** A preset without structures: name, item shown, biome, layers from the top down. */
    public static void func_146425_a(String name, Item icon, BiomeGenBase biome, FlatLayerInfo... layers) {
        func_146421_a(name, icon, biome, null, layers);
    }

    /** The same with the names of its structures and features ({@code village}, {@code decoration}, ...). */
    public static void func_146421_a(String name, Item icon, BiomeGenBase biome, List features, FlatLayerInfo... layers) {
        FlatPresets1710.add(name, icon, biome, features, layers == null ? List.of() : Arrays.asList(layers));
    }
}
