package org.kylebeep.legacyconnector.v1_7_10.adapter;

import com.google.gson.JsonObject;
import java.util.concurrent.atomic.AtomicInteger;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_7_10.net.minecraft.item.crafting.IRecipe;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import org.kylebeep.legacyconnector.v1_7_10.bridge.RecipeBridge;

/**
 * A crafting recipe that is a custom legacy {@link IRecipe} (IC2's AdvRecipe, AE2's recipes, Blood Orb recipes, ...): the
 * data pack only names it by index, matching and the result come from the legacy object, which sees a view of the grid.
 */
public final class LegacyCraftingRecipe implements CraftingRecipe {
    public static final DeferredRegister<RecipeSerializer<?>> REGISTER = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "legacyconnector");
    public static final RegistryObject<RecipeSerializer<LegacyCraftingRecipe>> SERIALIZER = REGISTER.register("legacy_recipe", Serializer::new);
    private static final AtomicInteger FAILURES = new AtomicInteger();

    private final ResourceLocation id;
    private final int index;
    private volatile NonNullList<net.minecraft.world.item.crafting.Ingredient> ingredients;

    public LegacyCraftingRecipe(ResourceLocation id, int index) {
        this.id = id;
        this.index = index;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    private IRecipe legacy() {
        return RecipeBridge.custom(index);
    }

    static InventoryCrafting view(CraftingContainer input) {
        var menu = new AbstractContainerMenu(null, 0) {
            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        };
        net.minecraft.core.NonNullList<ItemStack> items = net.minecraft.core.NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) items.set(i, input.getItem(i));
        return new InventoryCrafting(new TransientCraftingContainer(menu, input.getWidth(), input.getHeight(), items));
    }

    static boolean isEmpty(CraftingContainer input) {
        for (int i = 0; i < input.getContainerSize(); i++) if (!input.getItem(i).isEmpty()) return false;
        return true;
    }

    static void failed(Throwable e) {
        if (FAILURES.incrementAndGet() <= 5) org.slf4j.LoggerFactory.getLogger("LegacyConnector/Recipes").warn("A custom legacy recipe failed: {}", e.toString());
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        IRecipe r = legacy();
        if (r == null) return false;
        // 1.7.10's CraftingManager never asked recipes about an empty grid, and some (Fisk's empty-gun and pizza box recipes) answer true for one
        if (isEmpty(input)) return false;
        try {
            return r.matches(view(input), World.mcc$wrap(level));
        } catch (RuntimeException | LinkageError e) {
            failed(e);
            return false;
        }
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        IRecipe r = legacy();
        if (r == null) return ItemStack.EMPTY;
        try {
            var out = r.getCraftingResult(view(input));
            return out == null ? ItemStack.EMPTY : legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$toModern(out);
        } catch (RuntimeException | LinkageError e) {
            failed(e);
            return ItemStack.EMPTY;
        }
    }

    /** The container items, plus what a recipe that declares more leaves ({@link LegacyRecipeRemainder}). */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
        NonNullList<ItemStack> left = CraftingRecipe.super.getRemainingItems(input);
        if (!(legacy() instanceof LegacyRecipeRemainder r)) return left;
        try {
            var extra = r.mcc$remainingItems(view(input));
            if (extra == null) return left;
            int width = gridSide(input.width());
            for (int i = 0; i < left.size(); i++) {
                int slot = i / input.width() * width + i % input.width(); // the view's slot of this input slot
                if (slot >= extra.length || extra[slot] == null) continue;
                ItemStack modern = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$toModern(extra[slot]);
                if (!modern.isEmpty()) left.set(i, modern.copy());
            }
        } catch (RuntimeException | LinkageError e) {
            failed(e);
        }
        return left;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        IRecipe r = legacy();
        try {
            var out = r == null ? null : r.getRecipeOutput();
            return out == null ? ItemStack.EMPTY : legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$toModern(out);
        } catch (RuntimeException | LinkageError e) {
            failed(e);
            return ItemStack.EMPTY;
        }
    }

    /**
     * What the legacy recipe takes ({@link LegacyRecipeInputs}), for what reads a recipe's ingredients: recipe scripts' input filters
     * ({@code remove({input: ...})}), recipe viewers. Matching stays the legacy recipe's.
     */
    @Override
    public NonNullList<net.minecraft.world.item.crafting.Ingredient> getIngredients() {
        NonNullList<net.minecraft.world.item.crafting.Ingredient> list = ingredients;
        if (list == null) ingredients = list = LegacyRecipeInputs.of(legacy());
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true; // the legacy code matches it, so the recipe book cannot place it: keep it out of the book
    }

    @Override
    public CraftingBookCategory category() {
        return CraftingBookCategory.MISC;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }

    private static final class Serializer implements RecipeSerializer<LegacyCraftingRecipe> {
        @Override
        public LegacyCraftingRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new LegacyCraftingRecipe(id, net.minecraft.util.GsonHelper.getAsInt(json, "index"));
        }

        @Override
        public LegacyCraftingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new LegacyCraftingRecipe(id, buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, LegacyCraftingRecipe recipe) {
            buf.writeVarInt(recipe.index);
        }
    }
}
