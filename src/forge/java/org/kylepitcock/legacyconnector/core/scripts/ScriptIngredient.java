package org.kylepitcock.legacyconnector.core.scripts;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.IIngredientSerializer;
import net.minecraftforge.fluids.FluidUtil;

/**
 * {@code legacyconnector:script}: an ingredient of a legacy script that a plain item or tag cannot say. {@code base}: the ingredient it
 * narrows (CraftTweaker's {@code onlyDamaged}, {@code onlyDamageAtLeast/AtMost/Between}: {@code min_damage}, {@code max_damage}); or
 * {@code fluid} and {@code amount}: any container holding at least that much of the fluid (a liquid used as an ingredient, which
 * CraftTweaker and MineTweaker matched by what the container held: buckets, mod tanks and cells). {@code nbt}: legacy data the stack's
 * custom data must contain (SNBT), as CraftTweaker matched an ingredient's tag. {@code conditions}: script conditions ({@code only},
 * {@code condition}) by their {@code ScriptFunctions} key, each of which the stack must pass; a side that did not run the scripts lets the
 * stack through (the server, which crafts, ran them).
 */
public final class ScriptIngredient extends Ingredient {
    public static final IIngredientSerializer<ScriptIngredient> SERIALIZER = new Serializer();

    private final Optional<Ingredient> base;
    private final Optional<ResourceLocation> fluid;
    private final int amount, minDamage, maxDamage;
    private final Optional<String> nbt;
    private final List<String> conditions;
    private ItemStack[] items;

    public ScriptIngredient(Optional<Ingredient> base, Optional<ResourceLocation> fluid, int amount, int minDamage, int maxDamage,
                            Optional<String> nbt, List<String> conditions) {
        super(Stream.empty());
        this.base = base;
        this.fluid = fluid;
        this.amount = amount;
        this.minDamage = minDamage;
        this.maxDamage = maxDamage;
        this.nbt = nbt;
        this.conditions = List.copyOf(conditions);
    }

    public static void register() {
        CraftingHelper.register(new ResourceLocation("legacyconnector", "script"), SERIALIZER);
    }

    @Override
    public boolean test(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (base.isPresent() && !base.get().test(stack)) return false;
        if (fluid.isPresent()) {
            Fluid wanted = fluidValue();
            var held = FluidUtil.getFluidContained(stack);
            if (wanted == Fluids.EMPTY || held.isEmpty() || !held.get().getFluid().isSame(wanted) || held.get().getAmount() < amount) return false;
        }
        if (nbt.isPresent()) {
            // a legacy tag matched as "contains": every key it names is in the stack's custom data (lists as subsets), other keys may be there too
            CompoundTag wanted = parsed();
            CompoundTag data = stack.getTag();
            if (wanted == null || data == null || !NbtUtils.compareNbt(wanted, data, true)) return false;
        }
        int damage = stack.isDamageableItem() ? stack.getDamageValue() : 0;
        if (minDamage >= 0 && damage < minDamage) return false;
        if (maxDamage >= 0 && damage > maxDamage) return false;
        if (!conditions.isEmpty()) {
            ScriptFunctions.Runner runner = ScriptFunctions.runner();
            if (runner != null) {
                for (String key : conditions) {
                    try {
                        if (!runner.condition(key, stack)) return false;
                    } catch (ScriptFunctions.Unknown e) {
                        // not this side's script, or it failed: the condition does not narrow
                    }
                }
            }
        }
        return true;
    }

    private CompoundTag parsed() {
        try {
            return TagParser.parseTag(nbt.get());
        } catch (CommandSyntaxException e) {
            return null;
        }
    }

    private Fluid fluidValue() {
        return fluid.map(BuiltInRegistries.FLUID::get).orElse(Fluids.EMPTY);
    }

    private Stream<ItemStack> stacks() {
        if (base.isPresent()) {
            CompoundTag data = nbt.isPresent() ? parsed() : null;
            return Arrays.stream(base.get().getItems()).map(s -> {
                if (data == null || data.isEmpty()) return s;
                ItemStack copy = s.copy();
                copy.getOrCreateTag().merge(data);
                return copy;
            });
        }
        Fluid f = fluidValue();
        // the fluid's bucket stands for its containers in recipe viewers
        if (f != Fluids.EMPTY && f.getBucket() != Items.AIR) return Stream.of(new ItemStack(f.getBucket()));
        return Stream.empty();
    }

    @Override
    public ItemStack[] getItems() {
        // not kept while empty: a tag base has no items before the tags are bound
        if (items == null || items.length == 0) items = stacks().toArray(ItemStack[]::new);
        return items;
    }

    @Override
    public it.unimi.dsi.fastutil.ints.IntList getStackingIds() {
        var out = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (ItemStack s : getItems()) out.add(net.minecraft.world.entity.player.StackedContents.getStackingIndex(s));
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
        j.addProperty("type", "legacyconnector:script");
        base.ifPresent(b -> j.add("base", b.toJson()));
        fluid.ifPresent(f -> j.addProperty("fluid", f.toString()));
        j.addProperty("amount", amount);
        j.addProperty("min_damage", minDamage);
        j.addProperty("max_damage", maxDamage);
        nbt.ifPresent(n -> j.addProperty("nbt", n));
        if (!conditions.isEmpty()) {
            JsonArray keys = new JsonArray();
            conditions.forEach(keys::add);
            j.add("conditions", keys);
        }
        return j;
    }

    private static final class Serializer implements IIngredientSerializer<ScriptIngredient> {
        @Override
        public ScriptIngredient parse(JsonObject j) {
            List<String> keys = new ArrayList<>();
            for (JsonElement e : GsonHelper.getAsJsonArray(j, "conditions", new JsonArray())) keys.add(e.getAsString());
            return new ScriptIngredient(j.has("base") ? Optional.of(Ingredient.fromJson(j.get("base"))) : Optional.empty(),
                    j.has("fluid") ? Optional.of(new ResourceLocation(GsonHelper.getAsString(j, "fluid"))) : Optional.empty(),
                    GsonHelper.getAsInt(j, "amount", 1), GsonHelper.getAsInt(j, "min_damage", -1), GsonHelper.getAsInt(j, "max_damage", -1),
                    j.has("nbt") ? Optional.of(GsonHelper.getAsString(j, "nbt")) : Optional.empty(), keys);
        }

        @Override
        public ScriptIngredient parse(FriendlyByteBuf buf) {
            return new ScriptIngredient(buf.readOptional(Ingredient::fromNetwork), buf.readOptional(FriendlyByteBuf::readResourceLocation), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readOptional(FriendlyByteBuf::readUtf), buf.readList(FriendlyByteBuf::readUtf));
        }

        @Override
        public void write(FriendlyByteBuf buf, ScriptIngredient i) {
            buf.writeOptional(i.base, (b, v) -> v.toNetwork(b));
            buf.writeOptional(i.fluid, FriendlyByteBuf::writeResourceLocation);
            buf.writeVarInt(i.amount);
            buf.writeVarInt(i.minDamage);
            buf.writeVarInt(i.maxDamage);
            buf.writeOptional(i.nbt, FriendlyByteBuf::writeUtf);
            buf.writeCollection(i.conditions, FriendlyByteBuf::writeUtf);
        }
    }
}
