package org.kylepitcock.legacyconnector.compat.forestry;

import forestry.api.ForestryCapabilities;
import forestry.api.apiculture.IBeeProtection;
import legacyconnector.v1_7_10.forestry.api.apiculture.IArmorApiarist;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.capabilities.RegisterCapabilitiesEvent;
import org.kylepitcock.legacyconnector.compat.forestry.base.IArmorApiaristHelperBase;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.EntityBridge;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.ItemBridge;

/**
 * Apiarist armour both ways: Forestry 4.x's helper for legacy code (a legacy {@link IArmorApiarist} item, or any modern item with
 * Forestry's bee protection capability, Forestry's own apiarist suit included), and the bee protection capability on every legacy item
 * that implements {@link IArmorApiarist}, so modern Forestry's bee effects respect legacy suits.
 */
public final class ApiaristArmor extends IArmorApiaristHelperBase {
    @Override
    public boolean isArmorApiarist(ItemStack stack, EntityLivingBase entity, String cause, boolean doProtect) {
        if (stack == null || stack.getItem() == null) return false;
        if (stack.getItem() instanceof IArmorApiarist a) return a.protectEntity(entity, stack, cause, doProtect);
        net.minecraft.world.item.ItemStack modern = stack.mcc$modern();
        if (modern.isEmpty()) return false;
        IBeeProtection p = modern.getCapability(ForestryCapabilities.BEE_PROTECTION);
        LivingEntity living = entity == null ? null : entity.mcc$entity() instanceof LivingEntity l ? l : null;
        return p != null && living != null && p.protectEntity(living, modern, null, doProtect);
    }

    @Override
    public boolean isArmorApiarist(ItemStack stack, EntityPlayer player, String cause, boolean doProtect) {
        return isArmorApiarist(stack, (EntityLivingBase) player, cause, doProtect);
    }

    @Override
    public int wearsItems(EntityLivingBase entity, String cause, boolean doProtect) {
        if (entity == null) return 0;
        int n = 0;
        for (int slot = 1; slot <= 4; slot++) if (isArmorApiarist(entity.getEquipmentInSlot(slot), entity, cause, doProtect)) n++;
        return n;
    }

    @Override
    public int wearsItems(EntityPlayer player, String cause, boolean doProtect) {
        return wearsItems((EntityLivingBase) player, cause, doProtect);
    }

    /** The bee protection capability for legacy apiarist armour items (called from the capability registration when the bridge runs). */
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        if (!ForestryBridge.active()) return;
        int n = 0;
        for (Item item : ItemBridge.modItems()) {
            if (!(item instanceof IArmorApiarist armor)) continue;
            for (net.minecraft.world.item.Item modern : item.mcc$variants.values()) {
                event.registerItem(ForestryCapabilities.BEE_PROTECTION, (stack, ctx) -> (entity, armorStack, cause, doProtect) -> {
                    Entity wrapped = EntityBridge.wrap(entity);
                    return wrapped instanceof EntityLivingBase l && armor.protectEntity(l, ItemStack.mcc$wrap(armorStack), "", doProtect);
                }, modern);
                n++;
            }
        }
        if (n > 0) org.kylepitcock.legacyconnector.compat.forestry.genetics.AlleleRegistry.LOG.info("Bee protection for {} legacy apiarist armour items", n);
    }
}
