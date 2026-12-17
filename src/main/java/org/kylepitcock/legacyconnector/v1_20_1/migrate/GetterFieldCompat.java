package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Reads of the fields that NeoForge 1.21.1 turns into getters (its ReplaceFieldWithGetterAccess coremod). A 1.20.1 mod opened them with an access transformer
 * and read them directly; those fields must stay private now, so the read becomes the getter, which also returns the value with biome and structure
 * modifiers applied (mc-calls.tsv {@code $get$} rows; the loader drops the access transformer lines).
 * <p>
 * A write ({@code $set$} rows) sets the field itself, by reflection (it is private and final). That is what the write did on Forge 1.20.1, whose coremod
 * already sent the game's own reads to the same getters: the game keeps using the modified value, and the mod's own later reads of the field see it
 * through the getter.
 */
public final class GetterFieldCompat {
    private GetterFieldCompat() {}

    public static Biome.ClimateSettings climateSettings(Biome biome) {
        return biome.getModifiedClimateSettings();
    }

    public static BiomeSpecialEffects specialEffects(Biome biome) {
        return biome.getModifiedSpecialEffects();
    }

    public static Structure.StructureSettings structureSettings(Structure structure) {
        return structure.getModifiedStructureSettings();
    }

    public static Block potted(FlowerPotBlock pot) {
        return pot.getPotted();
    }

    public static void setClimateSettings(Biome biome, Biome.ClimateSettings value) {
        write(Biome.class, "climateSettings", biome, value);
    }

    public static void setSpecialEffects(Biome biome, BiomeSpecialEffects value) {
        write(Biome.class, "specialEffects", biome, value);
    }

    public static void setStructureSettings(Structure structure, Structure.StructureSettings value) {
        write(Structure.class, "settings", structure, value);
    }

    public static void setPotted(FlowerPotBlock pot, Block value) {
        write(FlowerPotBlock.class, "potted", pot, value);
    }

    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();

    private static void write(Class<?> owner, String name, Object target, Object value) {
        try {
            Field f = FIELDS.get(owner.getName() + "." + name);
            if (f == null) {
                f = owner.getDeclaredField(name);
                f.setAccessible(true);
                FIELDS.put(owner.getName() + "." + name, f);
            }
            f.set(target, value);
        } catch (ReflectiveOperationException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/GetterFields").warn("Could not set {}.{} of {}: {}", owner.getSimpleName(), name, target, e.toString());
        }
    }
}
