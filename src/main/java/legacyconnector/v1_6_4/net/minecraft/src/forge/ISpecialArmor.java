package legacyconnector.v1_6_4.net.minecraft.src.forge;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.DamageSource;

/**
 * Forge 3.x's armour with its own damage rules. It IS the shim's Forge armour interface, so the layer's armour path
 * ({@code ISpecialArmor.ArmorProperties.ApplyArmor} on incoming damage) applies it with no second implementation. The parameter type is
 * {@code EntityLivingBase} because the loader names every {@code EntityLiving} of a 1.2.5 jar's signatures that way; the covariant
 * {@code forge.ArmorProperties} return makes the compiler emit the bridge method the shared interface needs.
 *
 * <p>Forge 1.x (Minecraft 1.0 and 1.1) had one method, {@code getProperties(player, damage, slot)}: a class that only has that one is asked through it by the defaults here.
 * Its {@code allowRegularComputation = false} (no ordinary armour rule for the whole hit) is not expressed: other worn pieces still count.
 */
public interface ISpecialArmor extends legacyconnector.v1_7_10.net.minecraftforge.common.ISpecialArmor {
    /** Forge 1.x's only method. */
    default legacyconnector.v1_6_4.net.minecraft.src.forge.ArmorProperties getProperties(EntityPlayer player, int damage, int slot) {
        return null;
    }

    @Override
    default legacyconnector.v1_6_4.net.minecraft.src.forge.ArmorProperties getProperties(EntityLivingBase player, ItemStack armor, DamageSource source, double damage, int slot) {
        legacyconnector.v1_6_4.net.minecraft.src.forge.ArmorProperties old = player instanceof EntityPlayer p ? getProperties(p, (int) damage, slot) : null;
        return old == null ? null : old.mcc$forHit(damage);
    }

    @Override
    default int getArmorDisplay(EntityPlayer player, ItemStack armor, int slot) {
        return this instanceof legacyconnector.v1_7_10.net.minecraft.item.ItemArmor a ? a.damageReduceAmount : 0;
    }

    @Override
    default void damageArmor(EntityLivingBase entity, ItemStack stack, DamageSource source, int damage, int slot) {}
}
