package legacyconnector.v1_12_2.net.minecraft.world;

/** Foliage tint by climate, from the modern foliage colour map (loaded on the client; the basic tint elsewhere). */
public class ColorizerFoliage {
    public static void setFoliageBiomeColorizer(int[] buffer) {
        net.minecraft.world.level.FoliageColor.init(buffer);
    }

    public static int getFoliageColor(double temperature, double humidity) {
        int c = net.minecraft.world.level.FoliageColor.get(temperature, humidity);
        if (c == -65281) return getFoliageColorBasic();
        return c != 0 ? c : org.kylebeep.legacyconnector.core.worldgen.LegacyBiomeColors.unloadedFoliage(temperature, humidity); // as for grass
    }

    public static int getFoliageColorPine() {
        return 6396257;
    }

    public static int getFoliageColorBirch() {
        return 8431445;
    }

    public static int getFoliageColorBasic() {
        return 4764952;
    }
}
