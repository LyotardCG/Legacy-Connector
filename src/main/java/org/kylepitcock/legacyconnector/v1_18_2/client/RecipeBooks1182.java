package org.kylepitcock.legacyconnector.v1_18_2.client;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.RecipeBookCategories;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.client.RecipeBookManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge 1.18.2's static {@code RecipeBookRegistry} (Forge 41 replaced it with {@code RegisterRecipeBookCategoriesEvent}): mods called it from client
 * setup (Farmer's Delight's cooking pot tabs). NeoForge fills {@link RecipeBookManager}'s maps from that event earlier, while the client starts; the
 * calls add to the same maps, which the recipe book reads when a screen opens.
 */
public final class RecipeBooks1182 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/RecipeBooks1182");

    private RecipeBooks1182() {}

    /** {@code RecipeBookRegistry.addCategoriesToType(type, categories)}. */
    public static void addCategoriesToType(RecipeBookType type, List<RecipeBookCategories> categories) {
        Map<RecipeBookType, List<RecipeBookCategories>> map = map("TYPE_CATEGORIES");
        if (map != null) synchronized (RecipeBooks1182.class) {
            List<RecipeBookCategories> all = new ArrayList<>(map.getOrDefault(type, List.of()));
            all.addAll(categories);
            map.put(type, List.copyOf(all));
        }
    }

    /** {@code RecipeBookRegistry.addAggregateCategories(search, categories)}. */
    public static void addAggregateCategories(RecipeBookCategories search, List<RecipeBookCategories> categories) {
        Map<RecipeBookCategories, List<RecipeBookCategories>> map = map("AGGREGATE_CATEGORIES");
        if (map != null) synchronized (RecipeBooks1182.class) {
            map.put(search, List.copyOf(categories));
        }
    }

    /** {@code RecipeBookRegistry.addCategoriesFinder(type, finder)}: 1.18.2 handed the finder the recipe, 1.21.1 the holder. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void addCategoriesFinder(RecipeType<?> type, Function finder) {
        Map<RecipeType<?>, Function<RecipeHolder<?>, RecipeBookCategories>> map = map("RECIPE_CATEGORY_LOOKUPS");
        if (map != null) synchronized (RecipeBooks1182.class) {
            map.put(type, holder -> (RecipeBookCategories) finder.apply(holder.value()));
        }
    }

    @SuppressWarnings("unchecked")
    private static <K, V> Map<K, V> map(String name) {
        try {
            Field f = RecipeBookManager.class.getDeclaredField(name);
            org.kylepitcock.legacyconnector.compat.jdk.ReflectionCompat.setAccessible(f, true);
            return (Map<K, V>) f.get(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.warn("Forge 1.18.2 recipe book categories cannot be added ({}); a legacy mod's recipe book tabs are missing", e.toString());
            return null;
        }
    }
}
