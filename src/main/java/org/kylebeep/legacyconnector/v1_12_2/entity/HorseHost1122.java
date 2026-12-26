package org.kylebeep.legacyconnector.v1_12_2.entity;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.AbstractHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/** Host of a 1.12.2 {@link AbstractHorse}: its rider's inventory key opens the horse's window, and commands reach its slots. */
public class HorseHost1122 extends MobHost1122 implements HasCustomInventoryScreen {
    public HorseHost1122(EntityType<? extends HorseHost1122> type, Level level, Entity adopted) {
        super(type, level, adopted);
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
        if (!level().isClientSide() && mcc$legacy() instanceof AbstractHorse horse && EntityBridge1122.wrap(player) instanceof EntityPlayer p) horse.openGUI(p);
    }

    /** The slots of 1.12's /replaceitem; the armour's (401) is the body slot (105) of the modern command. */
    @Override
    public SlotAccess getSlot(int slot) {
        int own = slot == 105 ? 401 : slot;
        if (own < 400 || !(mcc$legacy() instanceof AbstractHorse horse)) return super.getSlot(slot);
        return new SlotAccess() {
            @Override
            public ItemStack get() {
                return Stacks1122.toModern(horse.mcc$replaceSlot(own));
            }

            @Override
            public boolean set(ItemStack stack) {
                return horse.replaceItemInInventory(own, Stacks1122.fromModern(stack));
            }
        };
    }
}
