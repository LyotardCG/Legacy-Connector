package org.kylebeep.legacyconnector.v1_12_2.adapter;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapedRecipes;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapelessRecipes;
import legacyconnector.v1_12_2.net.minecraftforge.common.crafting.CompoundIngredient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.AbstractIngredient;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.IIngredientSerializer;
import org.kylebeep.legacyconnector.api.internal.RecipeRewrites;
import org.kylebeep.legacyconnector.core.pack.RecipeStacks;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/**
 * {@code legacyconnector:legacy_ingredient}: asks the ingredient in a slot of the legacy recipe {@code legacy}, whose class is a mod's own; shows
 * {@code stacks}. Without a recipe it matches by item, as a 1.12 stack ingredient did, and shows the stacks with their NBT.
 * Forge 1.20.1 port of upstream's {@code LegacyRecipes1122.OwnIngredient} and {@code ShownStacks} (NeoForge ingredient types).
 */
public final class OwnIngredient1122 extends AbstractIngredient {
    public static final String TYPE = "legacyconnector:legacy_ingredient";
    private static final IIngredientSerializer<OwnIngredient1122> SERIALIZER = new Serializer();
    private final String legacy;
    private final int slot, part;
    private final List<ItemStack> stacks;

    public OwnIngredient1122(String legacy, int slot, int part, List<ItemStack> stacks) {
        super(Stream.empty());
        this.legacy = legacy;
        this.slot = slot;
        this.part = part;
        this.stacks = List.copyOf(stacks);
    }

    public static OwnIngredient1122 shown(List<ItemStack> stacks) {
        return new OwnIngredient1122("", 0, -1, stacks);
    }

    static void register() {
        CraftingHelper.register(new ResourceLocation(TYPE), SERIALIZER);
    }

    private legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient own() {
        var r = LegacyRecipes1122.legacy(legacy);
        var slots = r instanceof ShapedRecipes s ? s.recipeItems : r instanceof ShapelessRecipes s ? s.recipeItems : null;
        var all = slots == null || slot < 0 || slot >= slots.size() ? null : slots.get(slot);
        if (part < 0) return all;
        return all instanceof CompoundIngredient c ? c.getChildren().stream().skip(part).findFirst().orElse(null) : null;
    }

    @Override
    public boolean test(ItemStack stack) {
        if (stack == null) return false;
        if (legacy.isEmpty()) return stacks.stream().anyMatch(s -> stack.is(s.getItem()));
        var own = own();
        if (own == null) return false;
        try {
            if (own.apply(Stacks1122.fromModern(stack))) return true;
            // an item an addon's group lets stand in for another, as in matches
            if (!stack.isEmpty() && RecipeRewrites.anyGroup()) {
                for (var other : RecipeRewrites.sameAs(stack.getItem())) {
                    ItemStack as = new ItemStack(other, stack.getCount());
                    if (stack.getTag() != null) as.setTag(stack.getTag().copy());
                    if (own.apply(Stacks1122.fromModern(as))) return true;
                }
            }
        } catch (RuntimeException | LinkageError e) {
            LegacyRecipes1122.failed(legacy, e);
        }
        return false;
    }

    @Override
    public ItemStack[] getItems() {
        return stacks.toArray(ItemStack[]::new);
    }

    @Override
    public it.unimi.dsi.fastutil.ints.IntList getStackingIds() {
        var out = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (ItemStack s : stacks) out.add(net.minecraft.world.entity.player.StackedContents.getStackingIndex(s));
        out.sort(it.unimi.dsi.fastutil.ints.IntComparators.NATURAL_COMPARATOR);
        return out;
    }

    @Override
    public boolean isEmpty() {
        return false;
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IIngredientSerializer<? extends Ingredient> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public JsonElement toJson() {
        JsonObject j = new JsonObject();
        j.addProperty("type", TYPE);
        j.addProperty("legacy", legacy);
        j.addProperty("slot", slot);
        if (part >= 0) j.addProperty("part", part);
        JsonArray shown = new JsonArray();
        for (ItemStack s : stacks) shown.add(RecipeStacks.encode(s));
        j.add("stacks", shown);
        return j;
    }

    private static final class Serializer implements IIngredientSerializer<OwnIngredient1122> {
        @Override
        public OwnIngredient1122 parse(JsonObject j) {
            List<ItemStack> stacks = new ArrayList<>();
            for (JsonElement e : GsonHelper.getAsJsonArray(j, "stacks")) stacks.add(CraftingHelper.getItemStack(e.getAsJsonObject(), true));
            return new OwnIngredient1122(GsonHelper.getAsString(j, "legacy"), GsonHelper.getAsInt(j, "slot"), GsonHelper.getAsInt(j, "part", -1), stacks);
        }

        @Override
        public OwnIngredient1122 parse(FriendlyByteBuf buf) {
            return new OwnIngredient1122(buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readList(FriendlyByteBuf::readItem));
        }

        @Override
        public void write(FriendlyByteBuf buf, OwnIngredient1122 i) {
            buf.writeUtf(i.legacy);
            buf.writeVarInt(i.slot);
            buf.writeVarInt(i.part);
            buf.writeCollection(i.stacks, FriendlyByteBuf::writeItem);
        }
    }
}
