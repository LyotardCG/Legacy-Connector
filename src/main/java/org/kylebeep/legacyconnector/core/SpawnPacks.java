package org.kylebeep.legacyconnector.core;

import java.util.function.Function;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * How many tries natural spawning makes for one pack of a hosted legacy mob. Up to 1.12.2 the smallest and largest group of a biome's spawn entry
 * counted only for the animals a new chunk gets; the spawner that runs every tick ({@code SpawnerAnimals}, {@code WorldEntitySpawner}) did not look
 * at them: it made four tries (to 1.8.9), or one to four at random (1.9 to 1.12.2). 1.13 is the first version that takes the entry's numbers, as
 * 1.21.1 does. The mob's own {@code getMaxSpawnedInChunk} ends a pack in all of them. Vanilla's and modern mods' mobs keep the game's rule; Beta
 * mobs have a spawner of their own.
 */
public final class SpawnPacks {
    private SpawnPacks() {}

    /** Replaceable in tests: the Minecraft version whose rule a hosted type follows, null for a type that is not hosted. */
    static Function<EntityType<?>, String> version = SpawnPacks::hostedVersion;

    private static String hostedVersion(EntityType<?> type) {
        try {
            if (org.kylebeep.legacyconnector.v1_7_10.entity.LegacyHosts.info(type) != null) return "1.7.10";
        } catch (LinkageError | RuntimeException ignored) {
            // the 1.7.10 host is not usable: not hosted by it
        }
        try {
            var info = org.kylebeep.legacyconnector.v1_12_2.entity.Hosts1122.info(type);
            if (info == null) return null;
            String source = LegacyCallers.sourceVersion(info.legacyClass());
            return source.isEmpty() ? "1.12.2" : source;
        } catch (LinkageError | RuntimeException ignored) {
            return null;
        }
    }

    /** The tries for a pack of {@code type}, or {@code given} (what the game drew from the spawn entry). */
    public static int tries(EntityType<?> type, RandomSource random, int given) {
        String v = version.apply(type);
        if (v == null) return given;
        return v.startsWith("1.7") || v.startsWith("1.8") ? 4 : Mth.ceil(random.nextFloat() * 4.0F);
    }
}
