package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.common.collect.Multimap;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

/**
 * Helpers of the bridges for mod overrides of Minecraft hooks that 1.21.1 removed or reshaped ({@code mc-bridges.tsv}, the audit's
 * {@code override-removed-method} package "item and entity hooks"): the generated 1.21.1-shaped method calls the mod's old method and converts what the
 * old signature cannot carry.
 */
public final class OverrideHooks1201 {
    private OverrideHooks1201() {}

    /** Built on first use: a Minecraft class loaded by this helper's own initialiser could not be mixed into any more (HelperStaticInitTest). */
    private static final class Slots {
        static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST,
                EquipmentSlot.HEAD};
    }

    // ------------------------------------------------------------------ Item.getDefaultAttributeModifiers(EquipmentSlot)

    /**
     * The bridge for {@code Item.getDefaultAttributeModifiers(ItemStack)} of a mod item that overrides the 1.20.1 slot method: the multimap of every slot becomes
     * one {@code ItemAttributeModifiers} (modifier ids come from the UUIDs, the vanilla base attack ids included; a modifier that holds in all six slots is
     * {@code ANY}).
     */
    public static ItemAttributeModifiers itemAttributes(Object self, ItemStack stack) {
        return self instanceof LegacyAttributeSource source ? convert(source) : ItemAttributeModifiers.EMPTY;
    }

    static ItemAttributeModifiers convert(LegacyAttributeSource source) {
        return convertSlots(source::getDefaultAttributeModifiers);
    }

    private static ItemAttributeModifiers convertSlots(java.util.function.Function<EquipmentSlot, Multimap<Attribute, AttributeModifier>> source) {
        Map<List<Object>, EnumSet<EquipmentSlot>> slots = new LinkedHashMap<>();
        for (EquipmentSlot slot : Slots.SLOTS) {
            Multimap<Attribute, AttributeModifier> map = source.apply(slot);
            if (map == null) continue;
            for (Map.Entry<Attribute, AttributeModifier> e : map.entries()) {
                if (e.getKey() == null || e.getValue() == null) continue;
                slots.computeIfAbsent(List.of(e.getKey(), e.getValue()), k -> EnumSet.noneOf(EquipmentSlot.class)).add(slot);
            }
        }
        ItemAttributeModifiers.Builder out = ItemAttributeModifiers.builder();
        for (Map.Entry<List<Object>, EnumSet<EquipmentSlot>> e : slots.entrySet()) {
            Attribute attribute = (Attribute) e.getKey().get(0);
            AttributeModifier modifier = (AttributeModifier) e.getKey().get(1);
            if (e.getValue().size() == Slots.SLOTS.length) {
                out.add(HolderCompat.holder(attribute), modifier, EquipmentSlotGroup.ANY);
            } else {
                for (EquipmentSlot slot : e.getValue()) out.add(HolderCompat.holder(attribute), modifier, EquipmentSlotGroup.bySlot(slot));
            }
        }
        return out.build();
    }

    private static final java.util.Set<Class<?>> FAILED_ATTRIBUTES = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * An item whose prototype already has an attribute component (a sword or tool built with the old constructors) is never asked for
     * {@code getDefaultAttributeModifiers(ItemStack)}: 1.21.1 only asks when the component is empty. The mod's override answered for every stack of the item
     * in 1.20.1, so it replaces the prototype's modifiers (its own {@code super} call already contributed them). A stack-sensitive override takes precedence
     * over the slot-only override, even if the prototype has no modifiers. A component the stack itself carries wins.
     */
    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        var item = stack.getItem();
        if (!(item instanceof LegacyStackAttributeSource) && !(item instanceof LegacyAttributeSource)) return;
        if (stack.getComponentsPatch().get(DataComponents.ATTRIBUTE_MODIFIERS) != null) return;
        if (FAILED_ATTRIBUTES.contains(item.getClass())) return;
        try {
            ItemAttributeModifiers modifiers;
            if (item instanceof LegacyStackAttributeSource source) {
                modifiers = convertSlots(slot -> source.getAttributeModifiers(slot, stack));
            } else {
                if (item.components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().isEmpty()) return;
                modifiers = convert((LegacyAttributeSource) item);
            }
            List<ItemAttributeModifiers.Entry> entries = new ArrayList<>(modifiers.modifiers());
            event.clearModifiers();
            for (ItemAttributeModifiers.Entry entry : entries) event.addModifier(entry.attribute(), entry.modifier(), entry.slot());
        } catch (Throwable failure) {
            if (FAILED_ATTRIBUTES.add(item.getClass())) {
                com.mojang.logging.LogUtils.getLogger().warn("Skipping failed legacy item attribute hook for {}", item.getClass().getName(), failure);
            }
        }
    }

    // ------------------------------------------------------------------ Item.getRarity(ItemStack)

    private static final ThreadLocal<ItemStack> IN_RARITY = new ThreadLocal<>();

    /**
     * What the mod's {@code getRarity(ItemStack)} says for the stack, or null (the item has no such override, or the call comes from inside the override: its
     * {@code super.getRarity(stack)} must reach the component).
     */
    public static Rarity legacyRarity(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof LegacyRaritySource source)) return null;
        ItemStack outer = IN_RARITY.get();
        if (outer == stack) return null;
        IN_RARITY.set(stack);
        try {
            return source.getRarity(stack);
        } finally {
            if (outer == null) IN_RARITY.remove();
            else IN_RARITY.set(outer);
        }
    }

    // ------------------------------------------------------------------ LivingEntity.getMobType()

    /** The result adapter of the {@code getMobType} to {@code isInvertedHealAndHarm} bridge: only undead mobs were healed by harming and harmed by healing. */
    public static boolean invertsHealAndHarm(LegacyMobType type) {
        return type == LegacyMobType.UNDEAD;
    }

    // ------------------------------------------------------------------ riding offsets

    /** The passenger attachment point 1.21.1 asks for: where the mod's {@code getPassengersRidingOffset()} put the seat above the vehicle's position. */
    public static Vec3 seatAbove(double offset) {
        return new Vec3(0.0D, offset, 0.0D);
    }

    /** The vehicle attachment point 1.21.1 asks of a passenger: the mod's {@code getMyRidingOffset()} moved the rider's feet by that much (positive = up). */
    public static Vec3 vehiclePointBelow(double offset) {
        return new Vec3(0.0D, -offset, 0.0D);
    }

    // ------------------------------------------------------------------ Entity.lerpTo, Mob.canBeLeashed

    /** The {@code teleport} argument of 1.20.1's {@code lerpTo} (the argument the 1.21.1 method lost): the call side passes true, so does the bridge. */
    public static boolean teleportFlag(int steps) {
        return true;
    }

    /**
     * The bridge for {@code canBeLeashed()} of a mod mob that overrides the 1.20.1 {@code canBeLeashed(Player)}: the player a leash action is for is the
     * nearest one within 16 blocks (the lead is used within reach). With nobody near, an override that reads the player throws; Minecraft's own answer
     * stands then.
     */
    public static boolean legacyCanBeLeashed(Object mob) {
        Player player = mob instanceof Entity entity ? entity.level().getNearestPlayer(entity, 16.0D) : null;
        try {
            return ((LegacyLeashSource) mob).canBeLeashed(player);
        } catch (NullPointerException e) {
            if (player != null) throw e;
            return !(mob instanceof Enemy);
        }
    }

    /** {@code super.canBeLeashed(player)} in a mod override: Minecraft's own answer (it must not dispatch back into the override). */
    public static boolean superCanBeLeashed(Mob mob, Player player) {
        return !(mob instanceof Enemy);
    }

    /** {@code mob.canBeLeashed(player)} on a Minecraft type: the answer of the mob's own (possibly bridged) {@code canBeLeashed()}. */
    public static boolean canBeLeashed(Mob mob, Player player) {
        return mob.canBeLeashed();
    }

}
