package org.kylebeep.legacyconnector.v1_12_2.entity;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.potion.Potion;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Items;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/**
 * Forge 1.12.2's curative items. Forge 1.20.1 still has them as items: a potion or an effect names those that end it, the milk bucket unless the mod says
 * otherwise, often nothing.
 */
public final class Cures1122 {
    private Cures1122() {}

    public static List<net.minecraft.world.item.ItemStack> modern(List<ItemStack> items) {
        List<net.minecraft.world.item.ItemStack> out = new ArrayList<>();
        if (items == null) return out;
        for (ItemStack stack : items) {
            if (stack == null || stack.isEmpty()) continue;
            var modern = Stacks1122.toModern(stack);
            if (!modern.isEmpty()) out.add(modern.copy());
        }
        return out;
    }

    /** The items that end an effect, or null when it is the milk bucket alone (the default). */
    public static List<ItemStack> own(MobEffectInstance effect) {
        var cures = effect.getCurativeItems();
        if (cures.size() == 1 && cures.get(0).is(Items.MILK_BUCKET)) return null;
        List<ItemStack> items = new ArrayList<>();
        for (var stack : cures) items.add(Stacks1122.fromModern(stack));
        return items;
    }

    /** What a new effect of {@code potion} is cured by, or null when the mod's potion does not answer {@code getCurativeItems}. */
    static List<net.minecraft.world.item.ItemStack> of(Potion potion) {
        if (potion == null || !Hosts1122.overrides(potion.getClass(), "getCurativeItems")) return null;
        try {
            return modern(potion.getCurativeItems());
        } catch (RuntimeException | LinkageError e) {
            Hosts1122.failed(potion.getClass(), "getCurativeItems", e);
            return null;
        }
    }
}
