package org.kylebeep.legacyconnector.v1_12_2.adapter;

import com.google.gson.JsonObject;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.inventory.Container;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.IRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;
/**
 * 1.12.2 crafting recipes that a data pack recipe alone cannot express. A mod's SUBCLASS of the shaped or shapeless recipe classes with
 * its own matching or result (upgrade recipes that keep the input's NBT, upgrade kits that only fit one tier) is generated with the
 * data pack's pattern, so recipe viewers show it normally, while matching and the result come from the legacy object. An ingredient that
 * a mod registered as a stack with NBT matches by item as 1.12 did, but is shown with that NBT.
 */
public final class LegacyRecipes1122 {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Recipes");
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "legacyconnector");
    private static final RegistryObject<RecipeSerializer<Shaped>> SHAPED = SERIALIZERS.register("legacy_shaped_1122", ShapedSerializer::new);
    private static final RegistryObject<RecipeSerializer<Shapeless>> SHAPELESS = SERIALIZERS.register("legacy_shapeless_1122", ShapelessSerializer::new);
    private static final RegistryObject<RecipeSerializer<Custom>> CUSTOM = SERIALIZERS.register("legacy_custom_1122", CustomSerializer::new);

    private static final DeferredHolder<IngredientType<?>, IngredientType<OwnIngredient>> OWN = INGREDIENTS.register("legacy_ingredient",
            () -> new IngredientType<>(OwnIngredient.CODEC));

    private static int failures;

    private LegacyRecipes1122() {}

    public static void register(IEventBus modBus) {
        SERIALIZERS.register(modBus);
    }

    public static String shapedType() {
        return "legacyconnector:legacy_shaped_1122";
    }

    public static String shapelessType() {
        return "legacyconnector:legacy_shapeless_1122";
    }

    /** An ingredient of the mod's own class: the legacy object says what it takes. */
    public static String ingredientType() {
        return "legacyconnector:legacy_ingredient";
    }

    /** A recipe class of the mod's own (neither shaped nor shapeless): matching, result and leftovers are all the legacy object's. */
    public static String customType() {
        return "legacyconnector:legacy_custom_1122";
    }

    /** Whether a mod class between the recipe's class and the layer's own declares matching or result logic. */
    public static boolean overridesLogic(IRecipe recipe) {
        if (recipe instanceof legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapedRecipes shaped && shaped.copyIngredientNBT) return true;
        for (Class<?> c = recipe.getClass(); c != null && !c.getName().startsWith("legacyconnector."); c = c.getSuperclass()) {
            if (org.kylebeep.legacyconnector.util.OwnMethods.declaresAny(c, m -> !m.isBridge() && !m.isStatic()
                    && (m.name().equals("getCraftingResult") && m.count() == 1 || m.name().equals("matches") && m.count() == 2))) return true;
        }
        return false;
    }

    /**
     * The registry by name: a crafting grid asks every delegating recipe, so a scan of the registry per question is too slow. Kept as text: 1.12
     * names may hold characters a 1.21 ResourceLocation rejects (a track mod's {@code mod:spike#1$1}).
     */
    private static final java.util.Map<String, IRecipe> BY_NAME = new java.util.concurrent.ConcurrentHashMap<>();

    private static IRecipe legacy(String id) {
        IRecipe known = BY_NAME.get(id);
        if (known != null && Registries1122.RECIPES.containsValue(known)) return known;
        BY_NAME.clear();
        for (var e : Registries1122.RECIPES.getEntries()) {
            if (e.getKey() != null) BY_NAME.put(e.getKey().toString(), e.getValue());
        }
        return BY_NAME.get(id);
    }

    /** The container the grid lies in (a recipe asks it for its crafting table or player: {@code inv.eventHandler}), or null. */
    private static Container window() {
        var menu = org.kylebeep.legacyconnector.core.CraftingWindow.current();
        if (menu == null) return null;
        try {
            return org.kylebeep.legacyconnector.v1_12_2.entity.MenuView1122.of(menu);
        } catch (RuntimeException | LinkageError e) {
            failed("(its window " + menu.getClass().getName() + ")", e);
            return null;
        }
    }

    /**
     * The grid as the legacy code expects it: a crafting table's 3x3 (or larger). Forge 1.20.1 hands recipes the whole grid (1.21 the trimmed
     * input, which upstream slides over the 3x3), so the stacks keep their own columns as in 1.12. {@code subst} swaps grouped items (see
     * {@link #SUBSTITUTED}).
     */
    private static InventoryCrafting grid(CraftingContainer input, java.util.Map<net.minecraft.world.item.Item, net.minecraft.world.item.Item> subst) {
        InventoryCrafting grid = new InventoryCrafting(window(), Math.max(3, input.getWidth()), Math.max(3, input.getHeight()));
        for (int y = 0; y < input.getHeight(); y++) {
            for (int x = 0; x < input.getWidth(); x++) {
                ItemStack s = input.getItem(x + y * input.getWidth());
                var to = s.isEmpty() || subst == null ? null : subst.get(s.getItem());
                if (to != null) {
                    ItemStack moved = new ItemStack(to, s.getCount());
                    if (s.getTag() != null) moved.setTag(s.getTag().copy());
                    s = moved;
                }
                grid.mcc$fill(x + y * grid.getWidth(), Stacks1122.fromModern(s));
            }
        }
        return grid;
    }

    private static void failed(String name, Throwable e) {
        if (failures++ < 5 || failures % 500 == 0) LOG.warn("The 1.12.2 recipe {} failed ({} so far): {}", name, failures, e.toString());
    }

    /**
     * Items an addon's group stands in for ({@code LegacyRecipes.sameThing}), per recipe, from the last match that needed them: the recipe's
     * displayed ingredients take the group, but its matching is the mod's own code, so a grouped item is handed to it as the member it
     * accepts. Result and leftovers are computed from the same substitution.
     */
    private static final java.util.Map<String, java.util.Map<net.minecraft.world.item.Item, net.minecraft.world.item.Item>> SUBSTITUTED = new java.util.concurrent.ConcurrentHashMap<>();
    /** Most substitutions tried per match (a grid of several grouped items multiplies the choices). */
    private static final int MAX_SUBSTITUTIONS = 64;

    private static boolean matches(String name, CraftingContainer input, Level level) {
        if (matchesAsIs(name, input, null, level)) {
            SUBSTITUTED.remove(name);
            return true;
        }
        if (input.isEmpty() || !org.kylebeep.legacyconnector.api.internal.RecipeRewrites.anyGroup()) return false;
        // the grouped items of the grid, each with the members it may stand for
        List<net.minecraft.world.item.Item> grouped = new java.util.ArrayList<>();
        List<List<net.minecraft.world.item.Item>> choices = new java.util.ArrayList<>();
        for (int i = 0; i < input.getContainerSize(); i++) {
            var item = input.getItem(i).getItem();
            if (input.getItem(i).isEmpty() || grouped.contains(item)) continue;
            var others = org.kylebeep.legacyconnector.api.internal.RecipeRewrites.sameAs(item);
            if (others.isEmpty()) continue;
            grouped.add(item);
            List<net.minecraft.world.item.Item> options = new java.util.ArrayList<>();
            options.add(item);
            options.addAll(others);
            choices.add(options);
        }
        if (grouped.isEmpty()) return false;
        int[] pick = new int[grouped.size()];
        for (int tried = 0; tried < MAX_SUBSTITUTIONS; tried++) {
            // next combination (the first, all items as they are, already failed)
            int k = 0;
            while (k < pick.length && ++pick[k] == choices.get(k).size()) pick[k++] = 0;
            if (k == pick.length) return false;
            java.util.Map<net.minecraft.world.item.Item, net.minecraft.world.item.Item> subst = new java.util.HashMap<>();
            for (int i = 0; i < pick.length; i++) if (pick[i] != 0) subst.put(grouped.get(i), choices.get(i).get(pick[i]));
            if (matchesAsIs(name, input, subst, level)) {
                SUBSTITUTED.put(name, java.util.Map.copyOf(subst));
                return true;
            }
        }
        return false;
    }

    private static boolean matchesAsIs(String name, CraftingContainer input, java.util.Map<net.minecraft.world.item.Item, net.minecraft.world.item.Item> subst, Level level) {
        IRecipe r = legacy(name);
        if (r == null || input.isEmpty()) return false;
        try {
            InventoryCrafting grid = grid(input, subst);
            if (!r.matches(grid, WorldBridge1122.wrap(level))) return false;
            var out = r.getCraftingResult(grid);
            return out != null && !out.isEmpty();
        } catch (RuntimeException | LinkageError e) {
            failed(name, e);
            return false;
        }
    }

    private static ItemStack assemble(String name, CraftingContainer input) {
        IRecipe r = legacy(name);
        if (r == null) return ItemStack.EMPTY;
        try {
            var out = r.getCraftingResult(grid(input, SUBSTITUTED.get(name)));
            // an addon's result swap (LegacyRecipes.resultAs), as the displayed recipe shows it
            return out == null ? ItemStack.EMPTY : org.kylebeep.legacyconnector.api.internal.RecipeRewrites.swapped(Stacks1122.toModern(out).copy());
        } catch (RuntimeException | LinkageError e) {
            failed(name, e);
            return ItemStack.EMPTY;
        }
    }

    /** Whether a mod class of the recipe says itself what stays in the grid. */
    private static final ClassValue<Boolean> OWN_LEFTOVERS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && !c.getName().startsWith("legacyconnector."); c = c.getSuperclass()) {
                if (org.kylebeep.legacyconnector.util.OwnMethods.declaresAny(c, m -> !m.isBridge() && !m.isStatic() && m.name().equals("getRemainingItems") && m.count() == 1)) return true;
            }
            return false;
        }
    };

    /** What the legacy recipe leaves in the grid; null for the game's own rule ({@code onlyOwn}: also when no class of the mod's has one). */
    private static NonNullList<ItemStack> leftovers(String name, CraftingInput input, boolean onlyOwn) {
        IRecipe r = legacy(name);
        if (r == null || onlyOwn && !OWN_LEFTOVERS.get(r.getClass())) return null;
        try {
            int[] at = placement(name);
            InventoryCrafting grid = grid(substitute(input, SUBSTITUTED.get(name)), at[0], at[1]);
            var left = r.getRemainingItems(grid);
            NonNullList<ItemStack> out = NonNullList.withSize(input.size(), ItemStack.EMPTY);
            for (int y = 0; y < input.height(); y++) {
                for (int x = 0; x < input.width(); x++) {
                    int slot = x + at[0] + (y + at[1]) * grid.getWidth();
                    if (left != null && slot < left.size()) out.set(x + y * input.width(), Stacks1122.toModern(left.get(slot)).copy());
                }
            }
            return out;
        } catch (RuntimeException | LinkageError e) {
            failed(name, e);
            return null;
        }
    }

    private static final class Shaped extends ShapedRecipe {
        private final String name;

        Shaped(ShapedRecipe from, String name) {
            super(from.getId(), from.getGroup(), from.category(), from.getWidth(), from.getHeight(), from.getIngredients(),
                    from.getResultItem(RegistryAccess.EMPTY));
            this.name = name;
        }

        @Override
        public boolean matches(CraftingContainer input, Level level) {
            return LegacyRecipes1122.matches(name, input, level);
        }

        @Override
        public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            return LegacyRecipes1122.assemble(name, input);
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            NonNullList<ItemStack> left = LegacyRecipes1122.leftovers(name, input, true);
            return left != null ? left : super.getRemainingItems(input);
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SHAPED.get();
        }
    }

    private static final class Shapeless extends ShapelessRecipe {
        private final String name;

        Shapeless(ShapelessRecipe from, String name) {
            super(from.getId(), from.getGroup(), from.category(), from.getResultItem(RegistryAccess.EMPTY), from.getIngredients());
            this.name = name;
        }

        @Override
        public boolean matches(CraftingContainer input, Level level) {
            return LegacyRecipes1122.matches(name, input, level);
        }

        @Override
        public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            return LegacyRecipes1122.assemble(name, input);
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            NonNullList<ItemStack> left = LegacyRecipes1122.leftovers(name, input, true);
            return left != null ? left : super.getRemainingItems(input);
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SHAPELESS.get();
        }
    }

    /** Special, so recipe books and viewers leave it to the mod's own JEI wrappers (1.12 JEI did not show unknown recipe classes either). */
    private static final class Custom extends net.minecraft.world.item.crafting.CustomRecipe {
        private final String name;
        private volatile NonNullList<Ingredient> ingredients;

        Custom(ResourceLocation id, String name) {
            super(id, CraftingBookCategory.MISC);
            this.name = name;
        }

        @Override
        public boolean matches(CraftingContainer input, Level level) {
            return LegacyRecipes1122.matches(name, input, level);
        }

        @Override
        public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            return LegacyRecipes1122.assemble(name, input);
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            NonNullList<ItemStack> left = LegacyRecipes1122.leftovers(name, input, false);
            return left != null ? left : super.getRemainingItems(input);
        }

        /**
         * The recipe's own ingredients ({@code IRecipe.getIngredients}), as the stacks each one shows, for what reads a recipe's ingredients
         * (recipe scripts' input filters, recipe viewers); matching stays the legacy recipe's.
         */
        @Override
        public NonNullList<Ingredient> getIngredients() {
            NonNullList<Ingredient> list = ingredients;
            if (list != null) return list;
            list = NonNullList.create();
            IRecipe r = legacy(name);
            try {
                if (r != null) for (var in : r.getIngredients()) {
                    if (in == null) continue;
                    List<ItemStack> shown = new java.util.ArrayList<>();
                    for (var stack : in.getMatchingStacks()) {
                        ItemStack modern = Stacks1122.toModern(stack);
                        if (!modern.isEmpty()) shown.add(modern.copy());
                    }
                    if (!shown.isEmpty()) list.add(ShownStacks.of(shown));
                }
            } catch (RuntimeException | LinkageError e) {
                failed(name, e);
            }
            ingredients = list;
            return list;
        }

        /** The legacy recipe's output ({@code IRecipe.getRecipeOutput}), for output filters and recipe viewers. */
        @Override
        public ItemStack getResultItem(net.minecraft.core.RegistryAccess registries) {
            IRecipe r = legacy(name);
            if (r == null) return ItemStack.EMPTY;
            try {
                var out = r.getRecipeOutput();
                return out == null ? ItemStack.EMPTY : Stacks1122.toModern(out).copy();
            } catch (RuntimeException | LinkageError e) {
                failed(name, e);
                return ItemStack.EMPTY;
            }
        }

        /** The recipe's own answer ({@code IRecipe.canFit}): the recipe book shows a 3x3 recipe in the 2x2 grid only when it fits. */
        @Override
        public boolean canCraftInDimensions(int width, int height) {
            IRecipe r = legacy(name);
            if (r == null) return true;
            try {
                return r.canFit(width, height);
            } catch (RuntimeException | LinkageError e) {
                failed(name, e);
                return true;
            }
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return CUSTOM.get();
        }
    }

    /** Kept as text: 1.12 names may hold characters a ResourceLocation rejects (a track mod's {@code mod:spike#1$1}). */
    private static String legacyName(JsonObject json) {
        return GsonHelper.getAsString(json, "legacy");
    }

    private static final class CustomSerializer implements RecipeSerializer<Custom> {
        @Override public Custom fromJson(ResourceLocation id, JsonObject json) {
            return new Custom(id, legacyName(json));
        }

        @Override public Custom fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new Custom(id, buf.readUtf());
        }

        @Override public void toNetwork(FriendlyByteBuf buf, Custom recipe) {
            buf.writeUtf(recipe.name);
        }
    }

    /** Vanilla's shaped format plus the legacy recipe name ({@code "legacy"}). */
    private static final class ShapedSerializer implements RecipeSerializer<Shaped> {
        @Override public Shaped fromJson(ResourceLocation id, JsonObject json) {
            return new Shaped(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json), legacyName(json));
        }

        @Override public Shaped fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            ShapedRecipe base = RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf);
            return new Shaped(base, buf.readUtf());
        }

        @Override public void toNetwork(FriendlyByteBuf buf, Shaped recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
            buf.writeUtf(recipe.name);
        }
    }

    private static final class ShapelessSerializer implements RecipeSerializer<Shapeless> {
        @Override public Shapeless fromJson(ResourceLocation id, JsonObject json) {
            return new Shapeless(RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json), legacyName(json));
        }

        @Override public Shapeless fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            ShapelessRecipe base = RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buf);
            return new Shapeless(base, buf.readUtf());
        }

        @Override public void toNetwork(FriendlyByteBuf buf, Shapeless recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buf, recipe);
            buf.writeUtf(recipe.name);
        }
    }

    /** Asks the ingredient in a slot of the legacy recipe {@code legacy}, whose class is a mod's own; shows {@code stacks}. */
    public record OwnIngredient(String legacy, int slot, int part, List<ItemStack> stacks) implements ICustomIngredient {
        public static final Codec<OwnIngredient> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("legacy").forGetter(OwnIngredient::legacy),
                Codec.INT.fieldOf("slot").forGetter(OwnIngredient::slot),
                Codec.INT.optionalFieldOf("part", -1).forGetter(OwnIngredient::part),
                Codec.list(ItemStack.STRICT_CODEC).fieldOf("stacks").forGetter(OwnIngredient::stacks)).apply(i, OwnIngredient::new));

        private legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient own() {
            IRecipe r = LegacyRecipes1122.legacy(legacy);
            var slots = r instanceof legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapedRecipes s ? s.recipeItems
                    : r instanceof legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapelessRecipes s ? s.recipeItems : null;
            var all = slots == null || slot < 0 || slot >= slots.size() ? null : slots.get(slot);
            if (part < 0) return all;
            return all instanceof legacyconnector.v1_12_2.net.minecraftforge.common.crafting.CompoundIngredient c
                    ? c.getChildren().stream().skip(part).findFirst().orElse(null) : null;
        }

        @Override
        public boolean test(ItemStack stack) {
            var own = own();
            if (own == null) return false;
            try {
                if (own.apply(Stacks1122.fromModern(stack))) return true;
                // an item an addon's group lets stand in for another, as in matches
                if (!stack.isEmpty() && org.kylebeep.legacyconnector.api.internal.RecipeRewrites.anyGroup()) {
                    for (var other : org.kylebeep.legacyconnector.api.internal.RecipeRewrites.sameAs(stack.getItem())) {
                        if (own.apply(Stacks1122.fromModern(stack.transmuteCopy(other, stack.getCount())))) return true;
                    }
                }
            } catch (RuntimeException | LinkageError e) {
                failed(legacy, e);
            }
            return false;
        }

        @Override
        public Stream<ItemStack> getItems() {
            return stacks.stream();
        }

        @Override
        public boolean isSimple() {
            return false;
        }

        @Override
        public IngredientType<?> getType() {
            return OWN.get();
        }
    }

    /** Matches by item, as a 1.12 stack ingredient did (NBT ignored), and shows the registered stacks with their NBT: vanilla 1.20.1's own stack ingredient does both. */
    public static final class ShownStacks {
        private ShownStacks() {}

        // shortcut: the NBT shown in viewers is lost when the ingredient goes through JSON (data pack); upgrade to a Forge IIngredientSerializer if that matters
        public static Ingredient of(List<ItemStack> stacks) {
            return Ingredient.of(stacks.stream());
        }
    }
}
