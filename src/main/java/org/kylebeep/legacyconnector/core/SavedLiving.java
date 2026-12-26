package org.kylebeep.legacyconnector.core;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

/**
 * What the old versions' {@code writeEntityToNBT}/{@code readEntityFromNBT} of a living entity share. A mod may hand them a tag of the old shape (its
 * own, or one an older version wrote) or one the present game wrote ({@code writeToNBT} of any entity here): both are read.
 */
public final class SavedLiving {
    private SavedLiving() {}

    /** The attributes and effects as the present game writes them, when the tag has them. */
    public static void present(LivingEntity entity, CompoundTag tag) {
        // Forge 1.20.1 port: 1.20.1 has 1.12.2's own keys (Attributes, ActiveEffects); its entries are told apart by a namespaced attribute name and by
        // the effect name Forge writes beside the number
        if (tag.contains("Attributes", Tag.TAG_LIST) && !entity.level().isClientSide()) {
            var list = tag.getList("Attributes", Tag.TAG_COMPOUND);
            if (!list.isEmpty() && list.getCompound(0).getString("Name").indexOf(':') >= 0) entity.getAttributes().load(list);
        }
        for (Tag t : tag.getList("ActiveEffects", Tag.TAG_COMPOUND)) if (((CompoundTag) t).contains("forge:id")) effect(entity, MobEffectInstance.load((CompoundTag) t));
    }

    /** An effect put back as it was saved: neither announced nor asked whether it may be, and its attribute changes are in the saved attributes. */
    public static void effect(LivingEntity entity, MobEffectInstance effect) {
        if (effect != null) entity.getActiveEffectsMap().put(effect.getEffect(), effect);
    }

    /** The stack as the present game writes it, or null for an old one (empty stacks are written alike). */
    public static ItemStack stack(LivingEntity entity, CompoundTag tag) {
        return OldStackTags.present(tag);
    }

    /**
     * Whether only an old version's reader can read this stack: one with {@code Damage} beside its {@code Count} (1.20.1 keeps it in {@code tag}), or a number
     * for its id. An empty entry is written alike.
     */
    public static boolean older(CompoundTag tag) {
        return tag.contains("Damage") || tag.contains("id") && !tag.contains("id", Tag.TAG_STRING);
    }

    /** Puts a loaded stack into its slot as the originals and the present game do: straight into the list, without a sound and without asking the mob. */
    public static void put(LivingEntity entity, net.minecraft.world.entity.EquipmentSlot slot, ItemStack stack) {
        if (slots(entity, slot) instanceof net.minecraft.core.NonNullList<ItemStack> list && slot.getIndex() < list.size()) list.set(slot.getIndex(), stack);
        else entity.setItemSlot(slot, stack);
    }

    private static Iterable<ItemStack> slots(LivingEntity entity, net.minecraft.world.entity.EquipmentSlot slot) {
        return switch (slot.getType()) {
            case HAND -> entity.getHandSlots();
            case ARMOR -> entity.getArmorSlots();
            default -> null;
        };
    }

    /** The game's own look at a lead: finds the saved holder, lets go of a dead one. It pulls nothing ({@code PathfinderMob.tickLeash}): the old game did that its way. */
    public static void checkLeash(Mob mob) {
        var access = (org.kylebeep.legacyconnector.mixin.MobGoalsAccess) mob;
        if (access.legacyconnector$leashInfoTag() != null) access.legacyconnector$findLeashHolder();
        var holder = mob.getLeashHolder();
        if (holder != null && (!mob.isAlive() || !holder.isAlive())) mob.dropLeash(true, true);
    }

    /** Whether the mob is on a lead, also when the holder is still to be found after loading. */
    public static boolean leashed(Mob mob) {
        return mob.isLeashed() || ((org.kylebeep.legacyconnector.mixin.MobGoalsAccess) mob).legacyconnector$leashInfoTag() != null;
    }

    /** Ties the mob to the saved holder, which the game looks for in the mob's next ticks; neither given: the lead falls down, as it did. */
    public static void leash(Mob mob, UUID holder, BlockPos knot) {
        if (holder == null && knot == null) {
            mob.dropLeash(false, true);
            return;
        }
        CompoundTag tag = holder != null ? new CompoundTag() : NbtUtils.writeBlockPos(knot);
        if (holder != null) tag.putUUID("UUID", holder);
        ((org.kylebeep.legacyconnector.mixin.MobGoalsAccess) mob).legacyconnector$leashInfoTag(tag);
    }
}
