package org.kylebeep.legacyconnector.core.worldgen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

/**
 * The names of the structures of legacy mods, as a modern mod gives them: {@code <mod>:<building>}, the biomes it stands in as
 * {@code #<mod>:has_structure/<building>} ({@code /locate biome}) and a structure tag {@code #<mod>:<building>} ({@code /locate structure}). Numbered
 * kinds of one building ({@code a_house1}, {@code a_house2}) share both tags. Until 0.6.2 the ids were {@code <mod>:legacy/<name>}, which chunks
 * of older worlds hold: those stay aliases.
 */
public final class LegacyStructureNames {
    /** Id of an older build to the one it has now. */
    private static final Map<ResourceLocation, ResourceLocation> RENAMED = new ConcurrentHashMap<>();

    private LegacyStructureNames() {}

    /** {@code AbyStronghold} -> {@code aby_stronghold}. */
    public static String snake(String name) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isUpperCase(c)) {
                char prev = i > 0 ? name.charAt(i - 1) : '_';
                char next = i + 1 < name.length() ? name.charAt(i + 1) : '_';
                if (Character.isLowerCase(prev) || Character.isDigit(prev) || (Character.isUpperCase(prev) && Character.isLowerCase(next))) sb.append('_');
                sb.append(Character.toLowerCase(c));
            } else {
                sb.append(Character.isLetterOrDigit(c) ? c : '_');
            }
        }
        return sb.toString().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
    }

    /** The name a map structure gives itself, without the mod's own in front: {@code LOTR.DwarvenMine} -> {@code dwarven_mine}. */
    public static String own(String mod, String name) {
        String snake = snake(name);
        return snake.startsWith(mod + "_") ? snake.substring(mod.length() + 1) : snake;
    }

    /** A free id {@code <namespace>:<name>}, or null when the name can be none; the one an older build gave ({@code legacy/<old>}) leads to it. */
    public static ResourceLocation id(String namespace, String name, String old, Predicate<ResourceLocation> taken) {
        if (name.isEmpty()) name = "unnamed";
        ResourceLocation id = ResourceLocation.tryBuild(namespace, name);
        if (id == null) return null;
        for (int n = 2; taken.test(id); n++) id = id.withPath(name + "_" + n);
        renamed(namespace, old, id);
        return id;
    }

    /** The older build's id for {@code old} (numbered as it numbered equal names) leads to {@code now}. */
    static void renamed(String namespace, String old, ResourceLocation now) {
        ResourceLocation before = ResourceLocation.tryBuild(namespace, "legacy/" + old);
        if (before == null) return;
        for (int n = 2; RENAMED.putIfAbsent(before, now) != null; n++) before = before.withPath("legacy/" + old + "_" + n);
    }

    /** The id a structure has now. */
    public static ResourceLocation current(ResourceLocation id) {
        return RENAMED.getOrDefault(id, id);
    }

    /** Chunks and commands with an older build's ids find the structures (a world's registries were loaded). */
    public static void addAliases(RegistryAccess access) {
        var structures = access.registry(Registries.STRUCTURE).orElse(null);
        if (structures == null) return;
        RENAMED.forEach((old, now) -> {
            if (!structures.containsKey(now) || structures.containsKey(old)) return;
            try {
                org.kylebeep.legacyconnector.forge.compat.RegistryAliases.add(structures, old, now);
            } catch (RuntimeException e) {
                LoggerFactory.getLogger("LegacyConnector/Structures").warn("No alias {} for the structure {}: {}", old, now, e.toString());
            }
        });
    }

    /** The building each id belongs to: the name without its number when several kinds share it, else the name itself. */
    static Map<ResourceLocation, ResourceLocation> buildings(Collection<ResourceLocation> ids, Predicate<ResourceLocation> others) {
        Map<ResourceLocation, Integer> kinds = new HashMap<>();
        for (ResourceLocation id : ids) kinds.merge(withoutNumber(id), 1, Integer::sum);
        Map<ResourceLocation, ResourceLocation> out = new HashMap<>();
        for (ResourceLocation id : ids) {
            ResourceLocation building = withoutNumber(id);
            out.put(id, kinds.get(building) > 1 && !others.test(building) ? building : id);
        }
        return out;
    }

    private static ResourceLocation withoutNumber(ResourceLocation id) {
        String path = id.getPath().replaceFirst("_?\\d+$", "");
        return path.isEmpty() ? id : id.withPath(path);
    }

    /** The biome tag of a building, {@code <mod>:has_structure/<building>}. */
    static ResourceLocation biomes(ResourceLocation building) {
        return building.withPrefix("has_structure/");
    }

    /** Writes the structure tags: building to its kinds. */
    static void tags(Map<ResourceLocation, ResourceLocation> buildings, Map<String, Supplier<byte[]>> out) {
        Map<ResourceLocation, List<String>> kinds = new TreeMap<>();
        buildings.forEach((id, building) -> kinds.computeIfAbsent(building, b -> new java.util.ArrayList<>()).add(id.toString()));
        kinds.forEach((building, ids) -> {
            JsonArray values = new JsonArray();
            ids.stream().sorted().forEach(values::add);
            JsonObject tag = new JsonObject();
            tag.add("values", values);
            byte[] bytes = tag.toString().getBytes(StandardCharsets.UTF_8);
            out.put("data/" + building.getNamespace() + "/tags/worldgen/structure/" + building.getPath() + ".json", () -> bytes);
        });
    }
}
