package legacyconnector.v1_12_2.net.minecraft.world;

/** Grass tint by climate, from the modern grass colour map (loaded on the client; the temperate tint elsewhere). */
public class ColorizerGrass {
    public static void setGrassBiomeColorizer(int[] buffer) {
        net.minecraft.world.level.GrassColor.init(buffer);
    }

    public static int getGrassColor(double temperature, double humidity) {
        int c = net.minecraft.world.level.GrassColor.get(temperature, humidity);
        if (c == -65281) return 0x91BD59;
        // no map is loaded (a dedicated server): the game's array is all zero, which is no colour of the map
        return c != 0 ? c : org.kylebeep.legacyconnector.core.worldgen.LegacyBiomeColors.unloadedGrass(temperature, humidity);
    }
}
