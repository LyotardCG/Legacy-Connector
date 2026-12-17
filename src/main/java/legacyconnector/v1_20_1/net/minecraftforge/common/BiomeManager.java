package legacyconnector.v1_20_1.net.minecraftforge.common;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.world.level.biome.Biome;

/**
 * Forge 1.18.2 - 1.20.1 {@code BiomeManager}: per-climate lists of weighted overworld biomes, and the "additional overworld biomes" list. Since 1.18 the
 * game's multi-noise overworld does not read these lists (Forge kept them for mods that read each other's entries), so here too they are only kept and
 * answered; NeoForge has no such class. A mod that wants its biome in the world places it the 1.21.1 way (biome modifiers, a region API).
 */
public class BiomeManager {
    private static final Map<BiomeType, List<BiomeEntry>> BIOMES = new EnumMap<>(BiomeType.class);
    private static final List<ResourceKey<Biome>> ADDITIONAL_OVERWORLD = new ArrayList<>();

    static {
        for (BiomeType type : BiomeType.values()) BIOMES.put(type, new ArrayList<>());
    }

    public static void addAdditionalOverworldBiomes(ResourceKey<Biome> biome) {
        synchronized (BiomeManager.class) {
            if (!ADDITIONAL_OVERWORLD.contains(biome)) ADDITIONAL_OVERWORLD.add(biome);
        }
    }

    public static ImmutableList<ResourceKey<Biome>> getAdditionalOverworldBiomes() {
        synchronized (BiomeManager.class) {
            return ImmutableList.copyOf(ADDITIONAL_OVERWORLD);
        }
    }

    public static BiomeType[] getBiomeTypes() {
        return BiomeType.values();
    }

    public static boolean addBiome(BiomeType type, BiomeEntry entry) {
        synchronized (BiomeManager.class) {
            return BIOMES.get(type).add(entry);
        }
    }

    public static boolean removeBiome(BiomeType type, BiomeEntry entry) {
        synchronized (BiomeManager.class) {
            return BIOMES.get(type).remove(entry);
        }
    }

    public static ImmutableList<BiomeEntry> getBiomes(BiomeType type) {
        synchronized (BiomeManager.class) {
            return ImmutableList.copyOf(BIOMES.get(type));
        }
    }

    public static boolean isTypeListModded(BiomeType type) {
        synchronized (BiomeManager.class) {
            return !BIOMES.get(type).isEmpty();
        }
    }

    public enum BiomeType {
        DESERT, DESERT_LEGACY, WARM, COOL, ICY;

        public static BiomeType create(String name) {
            throw new UnsupportedOperationException("BiomeManager.BiomeType." + name + " can not be added on this game");
        }
    }

    public static class BiomeEntry extends WeightedEntry.IntrusiveBase {
        private final ResourceKey<Biome> key;

        public BiomeEntry(ResourceKey<Biome> key, int weight) {
            super(weight);
            this.key = key;
        }

        public ResourceKey<Biome> getKey() {
            return key;
        }
    }
}
