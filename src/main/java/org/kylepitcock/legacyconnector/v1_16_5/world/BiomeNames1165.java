package org.kylepitcock.legacyconnector.v1_16_5.world;

import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.core.VanillaBiomeIds;

/**
 * A 1.16 mod looking a vanilla biome up by name ({@code registry.getOptional(new ResourceLocation("minecraft:snowy_tundra"))}, a biome list in its own
 * data files): 1.18 renamed many vanilla biomes, so a name the registry does not know is asked again under the 1.21.1 name from the shared table
 * ({@link VanillaBiomeIds}). A biome 1.18 removed without a successor stays absent, as does every other name; other registries are not touched.
 */
public final class BiomeNames1165 {
    private BiomeNames1165() {
    }

    /** {@code registry.getOptional(id)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Optional getOptional(Registry registry, ResourceLocation id) {
        Optional found = registry.getOptional(id);
        if (found.isPresent()) return found;
        ResourceLocation current = current(registry, id);
        return current == null ? found : registry.getOptional(current);
    }

    /** {@code registry.get(id)}. */
    public static Object get(Registry<?> registry, ResourceLocation id) {
        Object found = registry.get(id);
        if (found != null) return found;
        ResourceLocation current = current(registry, id);
        return current == null ? null : registry.get(current);
    }

    /** {@code registry.containsKey(id)}. */
    public static boolean containsKey(Registry<?> registry, ResourceLocation id) {
        if (registry.containsKey(id)) return true;
        ResourceLocation current = current(registry, id);
        return current != null && registry.containsKey(current);
    }

    /** The 1.21.1 name of a renamed vanilla biome name looked up in a biome registry, else null. */
    static ResourceLocation current(Registry<?> registry, ResourceLocation id) {
        if (id == null || !"minecraft".equals(id.getNamespace()) || !Registries.BIOME.equals(registry.key())) return null;
        String name = id.toString();
        String current = VanillaBiomeIds.current(name);
        return current == null || current.equals(name) ? null : ResourceLocation.parse(current);
    }
}
