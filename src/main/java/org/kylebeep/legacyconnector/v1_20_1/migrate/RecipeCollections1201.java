package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * The recipe book's {@code RecipeCollection} (one button of the book: the recipes of a group) as every version up to 1.20.1 had it. It held recipes; since
 * 1.20.2 it holds {@code RecipeHolder}s, with the same erased descriptors, so a mod's own recipe screen linked and then failed its cast to {@code Recipe}
 * in the middle of {@code init()} (the screen stayed open half built and the next frame threw). Client only; reached from {@code mc-calls.tsv}.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class RecipeCollections1201 {
    private RecipeCollections1201() {}

    /** {@code getRecipes()}. */
    public static List getRecipes(RecipeCollection collection) {
        return recipes(collection.getRecipes());
    }

    /** {@code getRecipes(onlyCraftable)}: a new list of the caller's own, as before. */
    public static List getRecipes(RecipeCollection collection, boolean onlyCraftable) {
        return recipes(collection.getRecipes(onlyCraftable));
    }

    /** {@code getDisplayRecipes(craftable)}: a new list of the caller's own (mods append the other half to it). */
    public static List getDisplayRecipes(RecipeCollection collection, boolean craftable) {
        return recipes(collection.getDisplayRecipes(craftable));
    }

    /** {@code isCraftable(recipe)}. */
    public static boolean isCraftable(RecipeCollection collection, Recipe recipe) {
        return recipe != null && collection.isCraftable(holderIn(collection.getRecipes(), recipe));
    }

    /** {@code new RecipeCollection(registryAccess, recipes)} of a mod that groups its recipes itself. */
    public static RecipeCollection create(RegistryAccess registries, List recipes) {
        return new RecipeCollection(registries, holders(recipes));
    }

    /** The constructor up to 1.19.3, which took no registries: the ones of the world the client is in. */
    public static RecipeCollection create(List recipes) {
        return create(worldRegistries(), recipes);
    }

    private static RegistryAccess worldRegistries() {
        net.minecraft.client.multiplayer.ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
        return level != null ? level.registryAccess() : RegistryAccess.EMPTY;
    }

    /** {@code ClientRecipeBook.setupCollections(recipes, registryAccess)} called by a mod with recipes. */
    public static void setupCollections(net.minecraft.client.ClientRecipeBook book, Iterable recipes, RegistryAccess registries) {
        List all = new ArrayList();
        for (Object o : recipes) all.add(o);
        book.setupCollections(holders(all), registries);
    }

    /** The same up to 1.19.3, without the registries. */
    public static void setupCollections(net.minecraft.client.ClientRecipeBook book, Iterable recipes) {
        setupCollections(book, recipes, worldRegistries());
    }

    /** The {@code recipes} field (accessors and access transformers); read only, as the immutable list it was filled with. */
    public static List recipesField(RecipeCollection collection) {
        return java.util.Collections.unmodifiableList(recipes(collection.getRecipes()));
    }

    /** The {@code craftable} field: a live set of recipes, a mod marks its own recipes in it. */
    public static Set craftable(RecipeCollection collection) {
        return view(collection, Fields.CRAFTABLE);
    }

    /** The {@code fitsDimensions} field, live like {@link #craftable}. */
    public static Set fitsDimensions(RecipeCollection collection) {
        return view(collection, Fields.FITS);
    }

    /** The {@code known} field, live like {@link #craftable}. */
    public static Set known(RecipeCollection collection) {
        return view(collection, Fields.KNOWN);
    }

    private static Set view(RecipeCollection collection, java.lang.reflect.Field field) {
        try {
            return new RecipeSetView((Set) field.get(collection), collection.getRecipes());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("RecipeCollection." + field.getName(), e);
        }
    }

    /** {@code ClientRecipeBook.setupCollections}' recipes, which a mod's handler reads as recipes. */
    public static Iterable recipesOf(Iterable holders) {
        List out = new ArrayList();
        for (Object o : holders) out.add(o instanceof RecipeHolder holder ? RecipeCompat.unwrap(holder) : o);
        return out;
    }

    private static List recipes(List holders) {
        return (List) recipesOf(holders);
    }

    static List holders(List recipes) {
        List out = new ArrayList(recipes.size());
        for (Object o : recipes) out.add(o instanceof Recipe recipe ? AbstractGaps1201.recipeHolder(recipe) : o);
        return out;
    }

    /** The holder the collection has for this recipe (the same object), else one under the id the recipe is known by. */
    static RecipeHolder holderIn(List<? extends RecipeHolder> holders, Recipe recipe) {
        for (RecipeHolder holder : holders) if (holder.value() == recipe) return holder;
        return AbstractGaps1201.recipeHolder(recipe);
    }

    private static final class Fields {
        static final java.lang.reflect.Field CRAFTABLE = field("craftable"), FITS = field("fitsDimensions"), KNOWN = field("known");

        private static java.lang.reflect.Field field(String name) {
            try {
                java.lang.reflect.Field f = RecipeCollection.class.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("RecipeCollection." + name, e);
            }
        }
    }

    /** A set of recipes over 1.21.1's set of holders: reads and writes go through. */
    static final class RecipeSetView extends java.util.AbstractSet {
        private final Set holders;
        private final List<? extends RecipeHolder> own;

        RecipeSetView(Set holders, List<? extends RecipeHolder> own) {
            this.holders = holders;
            this.own = own;
        }

        private Object holder(Object recipe) {
            return recipe instanceof Recipe r ? holderIn(own, r) : recipe;
        }

        @Override
        public boolean add(Object recipe) {
            return holders.add(holder(recipe));
        }

        @Override
        public boolean remove(Object recipe) {
            return holders.remove(holder(recipe));
        }

        @Override
        public boolean contains(Object recipe) {
            return holders.contains(holder(recipe));
        }

        @Override
        public void clear() {
            holders.clear();
        }

        @Override
        public int size() {
            return holders.size();
        }

        @Override
        public java.util.Iterator iterator() {
            java.util.Iterator it = holders.iterator();
            return new java.util.Iterator() {
                @Override
                public boolean hasNext() {
                    return it.hasNext();
                }

                @Override
                public Object next() {
                    return it.next() instanceof RecipeHolder holder ? RecipeCompat.unwrap(holder) : null;
                }

                @Override
                public void remove() {
                    it.remove();
                }
            };
        }
    }
}
