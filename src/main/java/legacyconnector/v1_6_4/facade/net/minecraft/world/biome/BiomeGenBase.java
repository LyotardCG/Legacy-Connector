package legacyconnector.v1_6_4.facade.net.minecraft.world.biome;

import legacyconnector.v1_6_4.net.minecraft.util.Ids;
import legacyconnector.v1_7_10.net.minecraft.block.Block;

/** Facade of the 1.7.10 shim's {@code BiomeGenBase} for 1.6.4 mods: the surface blocks were block id bytes. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class BiomeGenBase {
    private BiomeGenBase() {}

    public static int getBiomeGrassColor(legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase self) {
        return self.getBiomeGrassColor(0, 64, 0);
    }

    /** {@code getFloatTemperature()}: the biome's temperature at sea level (1.7.10 takes the position, for the cooling above y 64). */
    public static float getFloatTemperature(legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase self) {
        return self.temperature;
    }

    public static int getBiomeFoliageColor(legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase self) {
        return self.getBiomeFoliageColor(0, 64, 0);
    }

    /** {@code setMinMaxHeight(min, max)}: 1.6.4's {@code minHeight}/{@code maxHeight} are 1.7.10's {@code rootHeight}/{@code heightVariation}, stored as given. */
    public static legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase setMinMaxHeight(
            legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase self, float min, float max) {
        self.rootHeight = min;
        self.heightVariation = max;
        return self;
    }

    private static final legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase[] VIEW =
            new legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase[256];

    /**
     * {@code BiomeGenBase.biomeList} as 1.6.4 had it: the vanilla biomes of that version (ids 0-22) and the mods' biomes. The 1.7.10 biomes
     * past that (Deep Ocean, the mutated variants at 128-167) were not there, so their ids read as free: mods check {@code biomeList[id]}
     * to see whether their configured id is taken, and threw on a slot that 1.6.4 never filled. Refreshed on every read (one array, so a
     * mod that keeps the reference sees the current state on its next read); a mod's write into the array is not kept.
     */
    public static synchronized legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase[] mcc$get$biomeList() {
        var all = legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase.getBiomeGenArray();
        int lastVanilla = legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase.mcc$lastIdEraVanillaBiome();
        for (int i = 0; i < VIEW.length; i++) {
            var b = i < all.length ? all[i] : null;
            VIEW[i] = b != null && (i <= lastVanilla || b.mcc$owner != null) ? b : null;
        }
        return VIEW;
    }

    private static Block blockOf(byte id, Block fallback) {
        Block b = Ids.block(id & 0xFF);
        return b != null ? b : fallback;
    }

    public static byte mcc$get$topBlock(legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase self) {
        return (byte) Ids.blockId(self.topBlock);
    }

    public static void mcc$set$topBlock(legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase self, byte id) {
        self.topBlock = blockOf(id, legacyconnector.v1_7_10.net.minecraft.init.Blocks.grass);
    }

    public static byte mcc$get$fillerBlock(legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase self) {
        return (byte) Ids.blockId(self.fillerBlock);
    }

    public static void mcc$set$fillerBlock(legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase self, byte id) {
        self.fillerBlock = blockOf(id, legacyconnector.v1_7_10.net.minecraft.init.Blocks.dirt);
    }
}
