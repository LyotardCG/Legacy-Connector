package org.kylebeep.legacyconnector.core;

import java.util.function.Function;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffers;

/**
 * Item stacks in the data of the game's own entities, for old mods that load one from a tag of the shape their version wrote ({@code id}, {@code Count},
 * {@code Damage}, {@code tag}): the cart's and the chested horse's {@code Items}, the frame's {@code Item}, the rocket, saddle, armour, a villager's
 * inventory and offers. The present game reads such an entry as one undamaged item, or as nothing. Hands and armour of mobs: {@link SavedLiving}.
 */
public final class OldStackTags {
    private static final String[] SINGLE = {"Item", "FireworksItem", "SaddleItem"};
    private static final String[] LISTS = {"Items", "Inventory", "EnderItems"};

    private OldStackTags() {}

    /** The stack of an entry in the present shape, or null when it is none: for the old versions' own readers, which mods hand entries of either shape. */
    public static ItemStack present(CompoundTag tag) {
        if (!tag.contains("Count") || !tag.contains("id", Tag.TAG_STRING) || SavedLiving.older(tag)) return null;
        ItemStack stack = ItemStack.of(tag);
        return stack.isEmpty() && tag.getByte("Count") > 0 ? null : stack; // a name only the old version knows
    }

    /**
     * The data as the present game reads it: the tag itself when no stack in it is old, else a copy with those converted. {@code stack} and
     * {@code offers} are the readers of the mod's version.
     */
    public static CompoundTag present(Entity entity, CompoundTag tag, Function<CompoundTag, ItemStack> stack, Function<CompoundTag, MerchantOffers> offers) {
        CompoundTag out = tag;
        for (String key : SINGLE) {
            if (!(tag.get(key) instanceof CompoundTag old) || !SavedLiving.older(old)) continue;
            out = shallow(out, tag);
            put(out, key, stack.apply(old));
        }
        if (entity instanceof AbstractHorse) {
            for (String key : new String[] {"ArmorItem", "DecorItem"}) {
                if (!(tag.get(key) instanceof CompoundTag old) || !SavedLiving.older(old)) continue;
                out = shallow(out, tag);
                put(out, key, stack.apply(old));
            }
        }
        for (String key : LISTS) {
            ListTag made = list(tag.get(key), stack);
            if (made != null) (out = shallow(out, tag)).put(key, made);
        }
        if (tag.get("Offers") instanceof CompoundTag old && oldOffers(old)) {
            out = shallow(out, tag);
            out.put("Offers", offers.apply(old).createTag());
        }
        return out;
    }

    private static ListTag list(Tag value, Function<CompoundTag, ItemStack> stack) {
        if (!(value instanceof ListTag old)) return null;
        ListTag out = null;
        for (int i = 0; i < old.size(); i++) {
            if (!(old.get(i) instanceof CompoundTag entry) || !SavedLiving.older(entry)) {
                if (out != null) out.add(old.get(i));
                continue;
            }
            if (out == null) {
                out = new ListTag();
                for (int j = 0; j < i; j++) out.add(old.get(j));
            }
            var read = stack.apply(entry);
            if (read.isEmpty()) continue;
            var made = read.save(new CompoundTag());
            if (entry.contains("Slot")) made.putByte("Slot", entry.getByte("Slot"));
            out.add(made);
        }
        return out;
    }

    private static boolean oldOffers(CompoundTag offers) {
        for (Tag t : offers.getList("Recipes", Tag.TAG_COMPOUND)) {
            if (SavedLiving.older(((CompoundTag) t).getCompound("buy")) || SavedLiving.older(((CompoundTag) t).getCompound("sell"))) return true;
        }
        return false;
    }

    private static void put(CompoundTag out, String key, ItemStack stack) {
        if (stack.isEmpty()) out.remove(key); else out.put(key, stack.save(new CompoundTag()));
    }

    private static CompoundTag shallow(CompoundTag out, CompoundTag tag) {
        if (out != tag) return out;
        CompoundTag copy = new CompoundTag();
        for (String key : tag.getAllKeys()) copy.put(key, tag.get(key));
        return copy;
    }
}
