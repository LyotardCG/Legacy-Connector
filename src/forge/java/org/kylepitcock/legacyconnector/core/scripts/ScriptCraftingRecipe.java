package org.kylepitcock.legacyconnector.core.scripts;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Crafting recipes of legacy scripts whose ingredients say what they leave in the grid (CraftTweaker / MineTweaker transformers):
 * {@code legacyconnector:script_shaped} and {@code script_shapeless} are the vanilla recipes plus a {@code remainders} list. Each rule names an
 * ingredient and what a slot it matches holds after crafting: {@code keep} (reuse, giveBack), {@code none} (noReturn), {@code damage}
 * (transformDamage: the item loses {@code damage} durability and breaks at its maximum) or {@code replace} (transformReplace: {@code item}).
 * Slots no rule matches keep the vanilla remainder (an emptied bucket, ...). {@code function} (a script transformer: {@code transform},
 * {@code transformNew}): what the slot holds is what the script function returns for the slot's stack.
 *
 * <p>Script functions of the recipe itself ({@link Functions}): {@code function} (CraftTweaker's recipe function) makes the result from the
 * recipe's output and the marked inputs ({@code marks}: mark name to the input's index in the pattern, or in the ingredient list of a
 * shapeless recipe), {@code action} runs once per craft by a player. They run through {@link ScriptFunctions}.
 */
public final class ScriptCraftingRecipe {
    private ScriptCraftingRecipe() {}

    /** One remainder rule. */
    public record Rule(Ingredient ingredient, String kind, int damage, ItemStack item, String function) {
        static List<Rule> list(JsonObject recipe) {
            List<Rule> out = new ArrayList<>();
            for (JsonElement e : GsonHelper.getAsJsonArray(recipe, "remainders", new JsonArray())) {
                JsonObject j = e.getAsJsonObject();
                out.add(new Rule(Ingredient.fromJson(j.get("ingredient")), GsonHelper.getAsString(j, "kind"), GsonHelper.getAsInt(j, "damage", 1),
                        j.has("item") ? ShapedRecipe.itemStackFromJson(j.getAsJsonObject("item")) : ItemStack.EMPTY, GsonHelper.getAsString(j, "function", "")));
            }
            return out;
        }

        static Rule read(FriendlyByteBuf buf) {
            return new Rule(Ingredient.fromNetwork(buf), buf.readUtf(), buf.readVarInt(), buf.readItem(), buf.readUtf());
        }

        void write(FriendlyByteBuf buf) {
            ingredient.toNetwork(buf);
            buf.writeUtf(kind);
            buf.writeVarInt(damage);
            buf.writeItem(item);
            buf.writeUtf(function);
        }

        public Rule(Ingredient ingredient, String kind, int damage, ItemStack item) {
            this(ingredient, kind, damage, item, "");
        }

        /** What a slot holding {@code stack} holds after crafting under this rule. */
        public ItemStack remainder(ItemStack stack) {
            return switch (kind) {
                case "keep" -> stack.copyWithCount(1);
                case "damage" -> {
                    ItemStack copy = stack.copyWithCount(1);
                    if (!copy.isDamageableItem()) yield copy;
                    int damaged = copy.getDamageValue() + Math.max(1, damage);
                    if (damaged >= copy.getMaxDamage()) yield ItemStack.EMPTY; // used up, as the legacy transformer broke it
                    copy.setDamageValue(damaged);
                    yield copy;
                }
                case "replace" -> item.copy();
                case "function" -> {
                    // the script transformer's stack; a side without the script, or a failed call, leaves the slot's own remainder
                    ScriptFunctions.Runner runner = ScriptFunctions.runner();
                    if (runner == null) yield null;
                    try {
                        ItemStack out = runner.transform(function, stack.copyWithCount(1), net.minecraftforge.common.ForgeHooks.getCraftingPlayer());
                        yield out == null ? ItemStack.EMPTY : out;
                    } catch (ScriptFunctions.Unknown e) {
                        yield null;
                    }
                }
                default -> ItemStack.EMPTY; // "none"
            };
        }
    }

    /** A recipe's script functions: {@code function} and {@code action} keys ("" for none), {@code marks}: mark to input index. */
    public record Functions(String function, String action, Map<String, Integer> marks) {
        static Functions of(JsonObject recipe) {
            Map<String, Integer> marks = new HashMap<>();
            for (var e : GsonHelper.getAsJsonObject(recipe, "marks", new JsonObject()).entrySet()) marks.put(e.getKey(), e.getValue().getAsInt());
            return new Functions(GsonHelper.getAsString(recipe, "function", ""), GsonHelper.getAsString(recipe, "action", ""), marks);
        }

        static Functions read(FriendlyByteBuf buf) {
            return new Functions(buf.readUtf(), buf.readUtf(), buf.readMap(FriendlyByteBuf::readUtf, FriendlyByteBuf::readVarInt));
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUtf(function);
            buf.writeUtf(action);
            buf.writeMap(marks, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeVarInt);
        }

        /**
         * The recipe's result: {@code result} (the recipe's own) when there is no recipe function or no side's script answers; the
         * function's stack, or empty when it returned null (CraftTweaker: no result).
         */
        ItemStack result(ItemStack result, Map<String, ItemStack> marked) {
            if (function.isEmpty()) return result;
            ScriptFunctions.Runner runner = ScriptFunctions.runner();
            if (runner == null) return result;
            try {
                ItemStack out = runner.recipe(function, result.copy(), marked, net.minecraftforge.common.ForgeHooks.getCraftingPlayer());
                return out == null ? ItemStack.EMPTY : out;
            } catch (ScriptFunctions.Unknown e) {
                return result;
            }
        }
    }

    /** The marked inputs of a shaped recipe's grid: as the pattern lies, or mirrored when only the mirror matches. */
    static Map<String, ItemStack> markedShaped(ShapedRecipe recipe, Map<String, Integer> marks, CraftingContainer input) {
        Map<String, ItemStack> out = new HashMap<>();
        if (marks.isEmpty()) return out;
        int w = recipe.getWidth();
        int h = recipe.getHeight();
        List<Ingredient> ingredients = recipe.getIngredients();
        // 1.20.1 hands the whole grid: the pattern can lie anywhere in it
        for (int dx = 0; dx <= input.getWidth() - w; dx++) {
            for (int dy = 0; dy <= input.getHeight() - h; dy++) {
                for (boolean mirrored : new boolean[] {false, true}) {
                    if (!liesAt(ingredients, w, h, input, dx, dy, mirrored)) continue;
                    for (var m : marks.entrySet()) {
                        int index = m.getValue();
                        if (index < 0 || index >= w * h) continue;
                        int x = index % w;
                        out.put(m.getKey(), at(input, dx + (mirrored ? w - 1 - x : x), dy + index / w).copy());
                    }
                    return out;
                }
            }
        }
        return out;
    }

    private static ItemStack at(CraftingContainer input, int x, int y) {
        return input.getItem(x + y * input.getWidth());
    }

    private static boolean liesAt(List<Ingredient> ingredients, int w, int h, CraftingContainer input, int dx, int dy, boolean mirrored) {
        for (int x = 0; x < input.getWidth(); x++) {
            for (int y = 0; y < input.getHeight(); y++) {
                int px = x - dx, py = y - dy;
                boolean inside = px >= 0 && py >= 0 && px < w && py < h;
                ItemStack stack = at(input, x, y);
                if (inside ? !ingredients.get((mirrored ? w - 1 - px : px) + py * w).test(stack) : !stack.isEmpty()) return false;
            }
        }
        return true;
    }

    /** The marked inputs of a shapeless recipe: each marked ingredient takes the first stack it accepts that no earlier one took. */
    static Map<String, ItemStack> markedShapeless(List<Ingredient> ingredients, Map<String, Integer> marks, CraftingContainer input) {
        Map<String, ItemStack> out = new HashMap<>();
        if (marks.isEmpty()) return out;
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < input.getContainerSize(); i++) if (!input.getItem(i).isEmpty()) stacks.add(input.getItem(i));
        boolean[] used = new boolean[stacks.size()];
        ItemStack[] byIngredient = new ItemStack[ingredients.size()];
        for (int k = 0; k < ingredients.size(); k++) {
            for (int s = 0; s < stacks.size(); s++) {
                if (!used[s] && ingredients.get(k).test(stacks.get(s))) {
                    used[s] = true;
                    byIngredient[k] = stacks.get(s);
                    break;
                }
            }
        }
        for (var m : marks.entrySet()) {
            int index = m.getValue();
            if (index >= 0 && index < byIngredient.length && byIngredient[index] != null) out.put(m.getKey(), byIngredient[index].copy());
        }
        return out;
    }

    /** Recipe actions: once per craft by a player, on the server, for the script recipe the grid holds. */
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !(event.getInventory() instanceof CraftingContainer grid)) return;
        CraftingContainer input = grid;
        var holder = player.level().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, player.level());
        if (holder.isEmpty()) return;
        Functions f = holder.get() instanceof Shaped s ? s.functions : holder.get() instanceof Shapeless s ? s.functions : null;
        if (f == null || f.action().isEmpty()) return;
        ScriptFunctions.Runner runner = ScriptFunctions.runner();
        if (runner == null) return;
        try {
            runner.action(f.action(), event.getCrafting().copy(), player);
        } catch (ScriptFunctions.Unknown e) {
            // logged by the runner
        }
    }

    /** The vanilla remainders with the rules applied: the first rule whose ingredient takes a slot's stack decides that slot. */
    public static NonNullList<ItemStack> apply(List<Rule> rules, CraftingContainer input, NonNullList<ItemStack> remainders) {
        for (int slot = 0; slot < input.getContainerSize() && slot < remainders.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) continue;
            for (Rule rule : rules) {
                if (rule.ingredient().test(stack)) {
                    ItemStack r = rule.remainder(stack);
                    if (r != null) remainders.set(slot, r);
                    break;
                }
            }
        }
        return remainders;
    }

    public static final DeferredRegister<RecipeSerializer<?>> REGISTER = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "legacyconnector");

    public static final RegistryObject<RecipeSerializer<Shaped>> SHAPED = REGISTER.register("script_shaped", () -> new RecipeSerializer<>() {
        @Override public Shaped fromJson(ResourceLocation id, JsonObject json) {
            return new Shaped(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json), Rule.list(json), Functions.of(json));
        }
        @Override public Shaped fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new Shaped(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf), buf.readList(Rule::read), Functions.read(buf));
        }
        @Override public void toNetwork(FriendlyByteBuf buf, Shaped recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
            buf.writeCollection(recipe.rules, (b, r) -> r.write(b));
            recipe.functions.write(buf);
        }
    });
    public static final RegistryObject<RecipeSerializer<Shapeless>> SHAPELESS = REGISTER.register("script_shapeless", () -> new RecipeSerializer<>() {
        @Override public Shapeless fromJson(ResourceLocation id, JsonObject json) {
            return new Shapeless(RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json), Rule.list(json), Functions.of(json));
        }
        @Override public Shapeless fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new Shapeless(RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buf), buf.readList(Rule::read), Functions.read(buf));
        }
        @Override public void toNetwork(FriendlyByteBuf buf, Shapeless recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buf, recipe);
            buf.writeCollection(recipe.rules, (b, r) -> r.write(b));
            recipe.functions.write(buf);
        }
    });

    public static void register(IEventBus modBus) {
        REGISTER.register(modBus);
        ScriptLootModifier.REGISTER.register(modBus);
        ScriptIngredient.register();
        MinecraftForge.EVENT_BUS.addListener(ScriptCraftingRecipe::onItemCrafted);
    }

    /** A vanilla shaped recipe with remainder rules and script functions. */
    public static final class Shaped extends ShapedRecipe {
        private final List<Rule> rules;
        private final Functions functions;

        public Shaped(ShapedRecipe delegate, List<Rule> rules, Functions functions) {
            super(delegate.getId(), delegate.getGroup(), delegate.category(), delegate.getWidth(), delegate.getHeight(), delegate.getIngredients(),
                    delegate.getResultItem(null), delegate.showNotification());
            this.rules = List.copyOf(rules);
            this.functions = functions;
        }

        public List<Rule> rules() {
            return rules;
        }

        public Functions functions() {
            return functions;
        }

        @Override
        public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            ItemStack result = super.assemble(input, registries);
            if (functions.function().isEmpty()) return result;
            return functions.result(result, markedShaped(this, functions.marks(), input));
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
            return apply(rules, input, super.getRemainingItems(input));
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SHAPED.get();
        }
    }

    /** A vanilla shapeless recipe with remainder rules and script functions. */
    public static final class Shapeless extends ShapelessRecipe {
        private final List<Rule> rules;
        private final Functions functions;

        public Shapeless(ShapelessRecipe delegate, List<Rule> rules, Functions functions) {
            super(delegate.getId(), delegate.getGroup(), delegate.category(), delegate.getResultItem(null), delegate.getIngredients());
            this.rules = List.copyOf(rules);
            this.functions = functions;
        }

        public List<Rule> rules() {
            return rules;
        }

        public Functions functions() {
            return functions;
        }

        @Override
        public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
            ItemStack result = super.assemble(input, registries);
            if (functions.function().isEmpty()) return result;
            return functions.result(result, markedShapeless(getIngredients(), functions.marks(), input));
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
            return apply(rules, input, super.getRemainingItems(input));
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SHAPELESS.get();
        }
    }
}
