package org.kylebeep.legacyconnector.v1_12_2.entity;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityPig;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemCarrotOnAStick;
import legacyconnector.v1_12_2.net.minecraft.item.ItemDye;
import legacyconnector.v1_12_2.net.minecraft.item.ItemSaddle;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/**
 * The game's saddle, dyes and carrot on a stick, used on a mod's own animal: in 1.12.2 they asked for {@code EntityPig} and {@code EntitySheep}, which a mod's
 * boar or ram is; the modern items ask for the modern classes, which its host is not.
 */
public final class AnimalItems1122 {
    private AnimalItems1122() {}

    /** A right click with the game's own item that the animal itself did not use. */
    static boolean interact(net.minecraft.world.item.ItemStack held, EntityPlayer player, EntityLivingBase target, EnumHand hand) {
        if (held.is(net.minecraft.world.item.Items.SADDLE)) return ItemSaddle.mcc$saddle(Stacks1122.view(held), player, target);
        if (!"minecraft".equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(held.getItem()).getNamespace())) return false;
        var stack = Stacks1122.view(held);
        return stack.getItem() == Items.DYE && ItemDye.mcc$dye(stack, target);
    }

    /** The carrot on a stick spurs a mod's pig its player rides. */
    static void rightClick(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem e) {
        if (e.isCanceled() || e.getLevel().isClientSide() || !e.getItemStack().is(net.minecraft.world.item.Items.CARROT_ON_A_STICK)
                || !(e.getEntity().getVehicle() instanceof Host1122 host) || !(host.mcc$legacy() instanceof EntityPig pig)
                || !(EntityBridge1122.wrap(e.getEntity()) instanceof EntityPlayer player)) return;
        var hand = e.getHand();
        var result = ItemCarrotOnAStick.mcc$spur(pig, player, player.getHeldItem(HookState1122.hand(hand)));
        if (result == null) return;
        LiveStacks1122.flushAll();
        e.getEntity().setItemInHand(hand, Stacks1122.toModern(result));
        e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        e.setCanceled(true);
    }
}
