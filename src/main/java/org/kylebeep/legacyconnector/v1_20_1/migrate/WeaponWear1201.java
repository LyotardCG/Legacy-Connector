package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * How a weapon wears when it hits. Up to 1.20.1 {@code hurtEnemy} did it: {@code SwordItem} and {@code TridentItem} took 1, {@code DiggerItem} 2, and a mod's
 * override that did not call it decided the wear alone. {@code HoeItem} took 1 up to 1.15.2, before it was a {@code DiggerItem}. 1.21.1 takes the same numbers in a second method, {@code postHurtEnemy}, after every hit whose
 * {@code hurtEnemy} answered true: a legacy sword that damages itself in its override wore twice as fast, and one that takes no damage wore at all.
 */
public final class WeaponWear1201 {
    private WeaponWear1201() {}

    /** {@code super.hurtEnemy(stack, target, attacker)} in a legacy item: the wear of the game's class above it, at that moment. */
    public static boolean superHurtEnemy(Item item, ItemStack stack, LivingEntity target, LivingEntity attacker) {
        int wear = wear(item);
        if (wear == 0) return false; // Item.hurtEnemy
        stack.hurtAndBreak(wear, attacker, EquipmentSlot.MAINHAND);
        return true;
    }

    static int wear(Item item) {
        return wear(item, item instanceof HoeItem ? version(item) : null);
    }

    static int wear(Item item, String version) {
        if (oldHoe(item, version)) return 1;
        return item instanceof DiggerItem ? 2 : item instanceof SwordItem || item instanceof TridentItem ? 1 : 0;
    }

    private static boolean oldHoe(Item item, String version) {
        return item instanceof HoeItem && DamageRules1201.inPlace(version) && DamageRules1201.minor(version) < 16;
    }

    /** The version of the mod an item is from: that of its class, or of the mod that registered a plain {@code new HoeItem(...)}. */
    private static String version(Item item) {
        String version = LegacyCallers.writtenFor(item.getClass());
        return version.isEmpty() ? LegacyCallers.registeredBy(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getNamespace()) : version;
    }

    /** In place of {@code postHurtEnemy} when the answer is true: the wear is taken already, or it is an old hoe's. */
    public static boolean replacesWear(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        Item item = stack.getItem();
        if (decidesWear(item)) return true;
        if (!(item instanceof HoeItem) || !oldHoe(item, version(item))) return false;
        superHurtEnemy(item, stack, target, attacker);
        return true;
    }

    /** A legacy mod's {@code item.hurtEnemy(stack, target, attacker)} on any item: with the wear the call had. */
    public static boolean hurtEnemy(Item item, ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean hit = item.hurtEnemy(stack, target, attacker);
        if (hit && !decidesWear(item) && !(stack.getItem() == item && replacesWear(stack, target, attacker))) item.postHurtEnemy(stack, target, attacker);
        return hit;
    }

    /** {@code ItemStack.hurtEnemy(LivingEntity, Player)}, which returned nothing, with the wear of the call. */
    public static void hurtEnemy(ItemStack stack, LivingEntity target, Player attacker) {
        if (stack.hurtEnemy(target, attacker)) stack.postHurtEnemy(target, attacker);
    }

    /** Whether the item's {@code hurtEnemy} is a legacy mod's (1.13.2 to 1.20.1) and so has done all the wear there is. */
    public static boolean decidesWear(Item item) {
        return OWN_HIT.get(item.getClass());
    }

    private static final ClassValue<Boolean> OWN_HIT = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            Class<?> owner = declaring(type);
            return owner != null && DamageRules1201.inPlace(LegacyCallers.writtenFor(owner));
        }
    };

    /** The class whose {@code hurtEnemy} an item of this class runs. */
    static Class<?> declaring(Class<?> type) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            if (OwnMethods1201.declared(c, "hurtEnemy", boolean.class, ItemStack.class, LivingEntity.class, LivingEntity.class) != null) return c;
        }
        return null;
    }
}
