package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Maps1122;
import org.kylebeep.legacyconnector.v1_12_2.client.MapDrawing1122;
import org.kylebeep.legacyconnector.v1_7_10.client.MapDrawing1710;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.7.10 (Forge) and 1.12.2 held every item whose class extends {@code ItemMap} as a map: both arms, or one with something in the other hand, and its picture.
 * 1.21.1 asks for its own map item class, which a hosted item is not, so a mod's map was a flat item. The hands are the game's, the picture is the mod's.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class HeldLegacyMapMixin {
    @WrapOperation(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"), require = 0)
    private boolean legacyconnector$heldAsMap(ItemStack stack, Item item, Operation<Boolean> original) {
        return original.call(stack, item) || item == Items.FILLED_MAP && (Maps1122.mapItem(stack) != null || MapDrawing1710.mapItem(stack) != null);
    }

    @Inject(method = "renderMap", at = @At("TAIL"), require = 0)
    private void legacyconnector$legacyPicture(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, CallbackInfo ci) {
        if (Maps1122.mapItem(stack) != null) MapDrawing1122.inHand(stack, pose, buffers, light);
        else if (MapDrawing1710.mapItem(stack) != null) MapDrawing1710.inHand(stack, pose, buffers, light);
    }
}
