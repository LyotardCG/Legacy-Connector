package org.kylebeep.legacyconnector.v1_7_10.entity;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemCarrotOnAStick;
import legacyconnector.v1_7_10.net.minecraft.item.ItemDye;
import legacyconnector.v1_7_10.net.minecraft.item.ItemSaddle;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;

/**
 * The game's saddle, dyes and carrot on a stick, used on a mod's own animal: up to 1.7.10 they asked for {@code EntityPig} and {@code EntitySheep}, which a
 * mod's boar or ram is; the modern items ask for the modern classes, which its host is not.
 */
public final class AnimalItems1710 {
    private AnimalItems1710() {}

    /** A right click with the game's own item that the animal itself did not use. */
    static boolean interact(net.minecraft.world.item.ItemStack held, EntityPlayer player, EntityLivingBase target) {
        if (held.isEmpty() || !vanilla(held)) return false;
        var stack = ItemStack.mcc$wrap(held);
        return (stack.getItem() instanceof ItemSaddle || stack.getItem() instanceof ItemDye) && stack.getItem().itemInteractionForEntity(stack, player, target);
    }

    private static boolean vanilla(net.minecraft.world.item.ItemStack stack) {
        return "minecraft".equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    /** The carrot on a stick spurs a mod's pig its player rides. */
    public static void rightClick(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem e) {
        if (e.isCanceled() || e.getLevel().isClientSide() || !e.getItemStack().is(net.minecraft.world.item.Items.CARROT_ON_A_STICK)
                || !(e.getEntity().getVehicle() instanceof LegacyMobHost host) || !(host.mcc$legacy() instanceof EntityPig)
                || !(EntityBridge.wrap(e.getEntity()) instanceof EntityPlayer player)) return;
        ItemStack stack = ItemStack.mcc$wrap(e.getItemStack());
        if (!(stack.getItem() instanceof ItemCarrotOnAStick stick)) return;
        ItemStack after = stick.onItemRightClick(stack, World.mcc$wrap(e.getLevel()), player);
        if (after != stack) e.getEntity().setItemInHand(e.getHand(), after.mcc$modern());
        e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        e.setCanceled(true);
    }
}
