package org.kylepitcock.legacyconnector.v1_18_2.world;

import com.mojang.serialization.Codec;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.Tags;

/**
 * Minecraft 1.18.2's {@code Biome.BiomeCategory} (1.19 replaced it with biome tags): the loader renames the enum to this one. A biome's category is
 * read from its tags, the vanilla {@code minecraft:is_*} ones and the common {@code c:is_*} ones, in the order 1.18.2's own biomes would be sorted.
 */
public enum BiomeCategory1182 implements StringRepresentable {
    NONE("none"), TAIGA("taiga"), EXTREME_HILLS("extreme_hills"), JUNGLE("jungle"), MESA("mesa"), PLAINS("plains"), SAVANNA("savanna"), ICY("icy"),
    THEEND("the_end"), BEACH("beach"), FOREST("forest"), OCEAN("ocean"), DESERT("desert"), RIVER("river"), SWAMP("swamp"), MUSHROOM("mushroom"),
    NETHER("nether"), UNDERGROUND("underground"), MOUNTAIN("mountain");

    public static final Codec<BiomeCategory1182> CODEC = StringRepresentable.fromEnum(BiomeCategory1182::values);
    private static final Map<String, BiomeCategory1182> BY_NAME = Arrays.stream(values()).collect(Collectors.toMap(BiomeCategory1182::getName, Function.identity()));

    private final String name;

    BiomeCategory1182(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public static BiomeCategory1182 byName(String name) {
        return BY_NAME.get(name);
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The category of a biome, from its tags (NONE for a biome no tag describes). */
    public static BiomeCategory1182 of(Holder<Biome> biome) {
        if (biome == null) return NONE;
        if (is(biome, BiomeTags.IS_NETHER, Tags.Biomes.IS_NETHER)) return NETHER;
        if (is(biome, BiomeTags.IS_END, Tags.Biomes.IS_END)) return THEEND;
        if (is(biome, Tags.Biomes.IS_UNDERGROUND, Tags.Biomes.IS_CAVE)) return UNDERGROUND;
        if (is(biome, Tags.Biomes.IS_MUSHROOM)) return MUSHROOM;
        if (is(biome, BiomeTags.IS_OCEAN, Tags.Biomes.IS_OCEAN)) return OCEAN;
        if (is(biome, BiomeTags.IS_RIVER, Tags.Biomes.IS_RIVER)) return RIVER;
        if (is(biome, BiomeTags.IS_BEACH, Tags.Biomes.IS_BEACH, Tags.Biomes.IS_STONY_SHORES)) return BEACH;
        if (is(biome, BiomeTags.IS_BADLANDS, Tags.Biomes.IS_BADLANDS)) return MESA;
        if (is(biome, BiomeTags.IS_JUNGLE, Tags.Biomes.IS_JUNGLE)) return JUNGLE;
        if (is(biome, BiomeTags.IS_SAVANNA, Tags.Biomes.IS_SAVANNA)) return SAVANNA;
        if (is(biome, Tags.Biomes.IS_SWAMP)) return SWAMP;
        if (is(biome, Tags.Biomes.IS_DESERT)) return DESERT;
        if (is(biome, Tags.Biomes.IS_MOUNTAIN_PEAK, Tags.Biomes.IS_MOUNTAIN_SLOPE)) return MOUNTAIN;
        if (is(biome, BiomeTags.IS_TAIGA, Tags.Biomes.IS_TAIGA)) return TAIGA;
        if (is(biome, Tags.Biomes.IS_WINDSWEPT, BiomeTags.IS_HILL, Tags.Biomes.IS_HILL)) return EXTREME_HILLS;
        if (is(biome, Tags.Biomes.IS_ICY, Tags.Biomes.IS_SNOWY_PLAINS)) return ICY;
        if (is(biome, BiomeTags.IS_FOREST, Tags.Biomes.IS_FOREST)) return FOREST;
        if (is(biome, BiomeTags.IS_MOUNTAIN, Tags.Biomes.IS_MOUNTAIN)) return MOUNTAIN;
        if (is(biome, Tags.Biomes.IS_PLAINS)) return PLAINS;
        return NONE;
    }

    /** Categories a mod set on a biome (1.18.2's field was writable: Architectury's biome modifications set it); weak, so a biome of a closed world goes. */
    private static final Map<Biome, BiomeCategory1182> SET = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** {@code biome.getBiomeCategory()} and a read of the {@code biomeCategory} field: the category a mod set, else the one its tags say. */
    public static BiomeCategory1182 of(Biome biome) {
        if (biome != null && !SET.isEmpty()) {
            BiomeCategory1182 set = SET.get(biome);
            if (set != null) return set;
        }
        return of(Biomes1182.holder(biome));
    }

    /** A write of the {@code biomeCategory} field: later reads of the biome's category answer it (null: back to its tags). */
    public static void set(Biome biome, BiomeCategory1182 category) {
        if (biome == null) return;
        if (category == null) SET.remove(biome);
        else SET.put(biome, category);
    }

    @SafeVarargs
    private static boolean is(Holder<Biome> biome, TagKey<Biome>... tags) {
        for (TagKey<Biome> tag : tags) {
            if (biome.is(tag)) return true;
        }
        return false;
    }
}
