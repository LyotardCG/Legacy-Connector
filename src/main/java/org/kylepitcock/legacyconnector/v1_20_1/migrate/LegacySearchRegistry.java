package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.SessionSearchTrees;
import net.minecraft.client.searchtree.SearchTree;
import net.minecraft.world.item.ItemStack;

/**
 * Stand-in for 1.20.1's client {@code SearchRegistry} (removed in 1.21: the creative and recipe-book search trees moved to the connection's
 * {@link SessionSearchTrees}). The loader renames {@code SearchRegistry}, its {@code Key} and {@code TreeBuilderSupplier} to these classes
 * ({@code mc-classes.tsv}; {@code RefreshableSearchTree} becomes {@link SearchTree}) and sends {@code Minecraft.getSearchTree/populateSearchTree} here
 * ({@code mc-calls.tsv}).
 * <ul>
 *   <li>{@link #CREATIVE_NAMES} / {@link #CREATIVE_TAGS} / {@link #RECIPE_COLLECTIONS}: the trees of the current connection (empty without one); populating
 *       the two creative keys rebuilds the connection's trees, the recipe tree is kept up to date by the game.</li>
 *   <li>Keys a mod makes itself: the mod's tree builder runs over the list last populated (empty before), as 1.20.1 did; the tree is rebuilt on
 *       every {@code populate}. One registry for the whole client ({@link #INSTANCE}).</li>
 * </ul>
 */
public class LegacySearchRegistry {
    public static final Key<ItemStack> CREATIVE_NAMES = new Key<>(SessionSearchTrees.CREATIVE_NAMES);
    public static final Key<ItemStack> CREATIVE_TAGS = new Key<>(SessionSearchTrees.CREATIVE_TAGS);
    public static final Key<net.minecraft.client.gui.screens.recipebook.RecipeCollection> RECIPE_COLLECTIONS = new Key<>(null);

    /** The registry of the client (1.20.1's {@code Minecraft.searchRegistry}). */
    public static final LegacySearchRegistry INSTANCE = new LegacySearchRegistry();

    private final Map<Key<?>, Entry<?>> trees = new ConcurrentHashMap<>();

    public LegacySearchRegistry() {}

    /** 1.20.1's {@code SearchRegistry.Key}: an identity token, optionally standing for one of the connection's vanilla trees. */
    public static class Key<T> {
        final SessionSearchTrees.Key vanilla;

        public Key() {
            this(null);
        }

        Key(SessionSearchTrees.Key vanilla) {
            this.vanilla = vanilla;
        }
    }

    /** 1.20.1's {@code SearchRegistry.TreeBuilderSupplier}: builds a tree over a list of values. */
    @FunctionalInterface
    public interface TreeBuilderSupplier<T> extends Function<List<T>, SearchTree<T>> {}

    private static final class Entry<T> {
        final TreeBuilderSupplier<T> builder;
        volatile SearchTree<T> tree;

        Entry(TreeBuilderSupplier<T> builder) {
            this.builder = builder;
            this.tree = builder.apply(List.of());
        }
    }

    public <T> void register(Key<T> key, TreeBuilderSupplier<T> builder) {
        if (key == null || builder == null || key == RECIPE_COLLECTIONS || key.vanilla != null) return; // the game builds its own trees
        trees.put(key, new Entry<>(builder));
    }

    @SuppressWarnings("unchecked")
    public <T> void populate(Key<T> key, List<T> values) {
        if (key == null) return;
        if (key.vanilla != null) {
            SessionSearchTrees session = session();
            if (session == null) return;
            Minecraft mc = Minecraft.getInstance();
            if (key == CREATIVE_TAGS) session.updateCreativeTags((List<ItemStack>) values);
            else if (key == CREATIVE_NAMES && mc.level != null) session.updateCreativeTooltips(mc.level.registryAccess(), (List<ItemStack>) values);
            return;
        }
        Entry<T> e = (Entry<T>) trees.get(key);
        if (e != null) e.tree = e.builder.apply(values == null ? List.of() : List.copyOf(values));
    }

    @SuppressWarnings("unchecked")
    public <T> SearchTree<T> getTree(Key<T> key) {
        if (key == null) return SearchTree.empty();
        if (key == RECIPE_COLLECTIONS || key.vanilla != null) {
            SessionSearchTrees session = session();
            if (session == null) return SearchTree.empty();
            if (key == RECIPE_COLLECTIONS) return (SearchTree<T>) session.recipes();
            return (SearchTree<T>) (key == CREATIVE_TAGS ? session.creativeTagSearch() : session.creativeNameSearch());
        }
        Entry<T> e = (Entry<T>) trees.get(key);
        return e == null ? SearchTree.empty() : e.tree;
    }

    /** 1.20.1's resource reload of the registry: the trees of the mods' keys are built again from their last lists by the next populate. */
    public void onResourceManagerReload(net.minecraft.server.packs.resources.ResourceManager manager) {}

    private static SessionSearchTrees session() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : connection.searchTrees();
    }

    // ---- Minecraft's members (mc-calls.tsv) ---------------------------------------------------------------------------------

    /** {@code minecraft.getSearchTree(key)}. */
    public static <T> SearchTree<T> getSearchTree(Minecraft minecraft, Key<T> key) {
        return INSTANCE.getTree(key);
    }

    /** {@code minecraft.populateSearchTree(key, values)}. */
    public static <T> void populateSearchTree(Minecraft minecraft, Key<T> key, List<T> values) {
        INSTANCE.populate(key, values);
    }

    /** {@code tree.refresh()} of 1.20.1's {@code RefreshableSearchTree}: 1.21.1's trees are built in one go, nothing to refresh. */
    public static void refresh(SearchTree<?> tree) {}
}
