package org.kylebeep.legacyconnector.v1_12_2.gui;

import legacyconnector.v1_12_2.net.minecraft.entity.passive.AbstractHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerHorseInventory;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import org.kylebeep.legacyconnector.v1_12_2.bridge.GuiBridge1122;

/** The inventory window of a mod's own horse: 1.12's container and screen, the horse named by its entity id as in 1.12's packet. */
public final class HorseWindow1122 {
    /** Stands where a mod id stands in the menu's opening data. */
    public static final String ID = "minecraft:horse_inventory";

    private HorseWindow1122() {}

    public static void open(ServerPlayer player, EntityPlayer legacy, AbstractHorse horse, IInventory inventory) {
        if (GuiBridge1122.menuType() == null) return;
        net.minecraftforge.network.NetworkHooks.openScreen(player, new SimpleMenuProvider((windowId, inv, p) -> new LegacyMenu1122(GuiBridge1122.menuType(), windowId, inv,
                new ContainerHorseInventory(EntityPlayer.mcc$get$inventory(legacy), inventory, horse, legacy), null), Component.empty()), buf -> {
                    buf.writeUtf(ID);
                    buf.writeVarInt(horse.getEntityId());
                    buf.writeInt(inventory.getSizeInventory());
                    buf.writeInt(0);
                    buf.writeInt(0);
                    buf.writeUtf(inventory.getDisplayName().getUnformattedText());
                });
    }
}
