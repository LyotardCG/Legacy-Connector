package org.kylebeep.legacyconnector.core.scripts;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.CommonHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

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
        public static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(Rule::ingredient),
                Codec.STRING.fieldOf("kind").forGetter(Rule::kind),
                Codec.INT.optionalFieldOf("damage", 1).forGetter(Rule::damage),
                ItemStack.OPTIONAL_CODEC.optionalFieldOf("item", ItemStack.EMPTY).forGetter(Rule::item),
                Codec.STRING.optionalFieldOf("function", "").forGetter(Rule::function)).apply(i, Rule::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Rule> STREAM = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, Rule::ingredient,
                ByteBufCodecs.STRING_UTF8, Rule::kind,
                ByteBufCodecs.VAR_INT, Rule::damage,
                ItemStack.OPTIONAL_STREAM_CODEC, Rule::item,
                ByteBufCodecs.STRING_UTF8, Rule::function,
                Rule::new);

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
                        ItemStack out = runner.transform(function, stack.copyWithCount(1), CommonHooks.getCraftingPlayer());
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
        public static final Functions NONE = new Functions("", "", Map.of());
        public static final Codec<Functions> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("function", "").forGetter(Functions::function),
                Codec.STRING.optionalFieldOf("action", "").forGetter(Functions::action),
                Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("marks", Map.of()).forGetter(Functions::marks))
                .apply(i, Functions::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Functions> STREAM = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Functions::function,
                ByteBufCodecs.STRING_UTF8, Functions::action,
                ByteBufCodecs.<RegistryFriendlyByteBuf, String, Integer, Map<String, Integer>>map(HashMap::new, ByteBufCodecs.STRING_UTF8,
                        ByteBufCodecs.VAR_INT), Functions::marks,
                Functions::new);

        /**
         * The recipe's result: {@code result} (the recipe's own) when there is no recipe function or no side's script answers; the
         * function's stack, or empty when it returned null (CraftTweaker: no result).
         */
        ItemStack result(ItemStack result, Map<String, ItemStack> marked) {
            if (function.isEmpty()) return result;
            ScriptFunctions.Runner runner = ScriptFunctions.runner();
            if (runner == null) return result;
            try {
                ItemStack out = runner.recipe(function, result.copy(), marked, CommonHooks.getCraftingPlayer());
                return out == null ? ItemStack.EMPTY : out;
            } catch (ScriptFunctions.Unknown e) {
                return result;
            }
        }
    }

    /** The marked inputs of a shaped recipe's grid: as the pattern lies, or mirrored when only the mirror matches. */
    static Map<String, ItemStack> markedShaped(ShapedRecipe recipe, Map<String, Integer> marks, CraftingInput input) {
        Map<String, ItemStack> out = new HashMap<>();
        if (marks.isEmpty()) return out;
        int w = recipe.getWidth();
        int h = recipe.getHeight();
        List<Ingredient> ingredients = recipe.getIngredients();
        boolean plain = input.width() == w && input.height() == h;
        for (int y = 0; plain && y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!ingredients.get(x + y * w).test(input.getItem(x, y))) {
                    plain = false;
                    break;
                }
            }
        }
        for (var m : marks.entrySet()) {
            int index = m.getValue();
            if (index < 0 || index >= w * h || input.width() != w || input.height() != h) continue;
            int x = index % w;
            int y = index / w;
            out.put(m.getKey(), input.getItem(plain ? x : w - 1 - x, y).copy());
        }
        return out;
    }

    /** The marked inputs of a shapeless recipe: each marked ingredient takes the first stack it accepts that no earlier one took. */
    static Map<String, ItemStack> markedShapeless(List<Ingredient> ingredients, Map<String, Integer> marks, CraftingInput input) {
        Map<String, ItemStack> out = new HashMap<>();
        if (marks.isEmpty()) return out;
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < input.size(); i++) if (!input.getItem(i).isEmpty()) stacks.add(input.getItem(i));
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
        if (player.level().isClientSide() || !(event.getInventory() instanceof net.minecraft.world.inventory.CraftingContainer grid)) return;
        CraftingInput input = grid.asCraftInput();
        var holder = player.level().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, player.level());
        if (holder.isEmpty()) return;
        Functions f = holder.get().value() instanceof Shaped s ? s.functions : holder.get().value() instanceof Shapeless s ? s.functions : null;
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
    public static NonNullList<ItemStack> apply(List<Rule> rules, CraftingInput input, NonNullList<ItemStack> remainders) {
        for (int slot = 0; slot < input.size() && slot < remainders.size(); slot++) {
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

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<Shaped>> SHAPED = REGISTER.register("script_shaped",
            () -> new RecipeSerializer<>() {
                @Override public MapCodec<Shaped> codec() { return Shaped.CODEC; }
                @Override public StreamCodec<RegistryFriendlyByteBuf, Shaped> streamCodec() { return Shaped.STREAM; }
            });
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<Shapeless>> SHAPELESS = REGISTER.register("script_shapeless",
            () -> new RecipeSerializer<>() {
                @Override public MapCodec<Shapeless> codec() { return Shapeless.CODEC; }
                @Override public StreamCodec<RegistryFriendlyByteBuf, Shapeless> streamCodec() { return Shapeless.STREAM; }
            });

    public static void register(IEventBus modBus) {
        REGISTER.register(modBus);
        ScriptIngredient.REGISTER.register(modBus);
        ScriptLootModifier.REGISTER.register(modBus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ScriptCraftingRecipe::onItemCrafted);
    }

    /** A vanilla shaped recipe with remainder rules and script functions. */
    public static final class Shaped extends ShapedRecipe {
        static final Codec<Shaped> CODEC = RecordCodecBuilder.create(i -> i.group(
                RecipeSerializer.SHAPED_RECIPE.codec().forGetter(r -> r.delegate),
                Rule.CODEC.listOf().optionalFieldOf("remainders", List.of()).forGetter(r -> r.rules),
                Functions.CODEC.forGetter(r -> r.functions)).apply(i, Shaped::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Shaped> STREAM = StreamCodec.composite(
                RecipeSerializer.SHAPED_RECIPE.streamCodec(), r -> r.delegate,
                Rule.STREAM.apply(ByteBufCodecs.list()), r -> r.rules,
                Functions.STREAM, r -> r.functions,
                Shaped::new);

        private final ShapedRecipe delegate;
        private final List<Rule> rules;
        private final Functions functions;

        public Shaped(ShapedRecipe delegate, List<Rule> rules) {
            this(delegate, rules, Functions.NONE);
        }

        public Shaped(ShapedRecipe delegate, List<Rule> rules, Functions functions) {
            super(delegate.getGroup(), delegate.category(), delegate.pattern, delegate.getResultItem(null), delegate.showNotification());
            this.delegate = delegate;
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
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack result = super.assemble(input, registries);
            if (functions.function().isEmpty()) return result;
            return functions.result(result, markedShaped(this, functions.marks(), input));
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            return apply(rules, input, super.getRemainingItems(input));
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SHAPED.get();
        }
    }

    /** A vanilla shapeless recipe with remainder rules and script functions. */
    public static final class Shapeless extends ShapelessRecipe {
        static final Codec<Shapeless> CODEC = RecordCodecBuilder.create(i -> i.group(
                RecipeSerializer.SHAPELESS_RECIPE.codec().forGetter(r -> r.delegate),
                Rule.CODEC.listOf().optionalFieldOf("remainders", List.of()).forGetter(r -> r.rules),
                Functions.CODEC.forGetter(r -> r.functions)).apply(i, Shapeless::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Shapeless> STREAM = StreamCodec.composite(
                RecipeSerializer.SHAPELESS_RECIPE.streamCodec(), r -> r.delegate,
                Rule.STREAM.apply(ByteBufCodecs.list()), r -> r.rules,
                Functions.STREAM, r -> r.functions,
                Shapeless::new);

        private final ShapelessRecipe delegate;
        private final List<Rule> rules;
        private final Functions functions;

        public Shapeless(ShapelessRecipe delegate, List<Rule> rules) {
            this(delegate, rules, Functions.NONE);
        }

        public Shapeless(ShapelessRecipe delegate, List<Rule> rules, Functions functions) {
            super(delegate.getGroup(), delegate.category(), delegate.getResultItem(null), delegate.getIngredients());
            this.delegate = delegate;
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
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack result = super.assemble(input, registries);
            if (functions.function().isEmpty()) return result;
            return functions.result(result, markedShapeless(getIngredients(), functions.marks(), input));
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            return apply(rules, input, super.getRemainingItems(input));
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SHAPELESS.get();
        }
    }
}
