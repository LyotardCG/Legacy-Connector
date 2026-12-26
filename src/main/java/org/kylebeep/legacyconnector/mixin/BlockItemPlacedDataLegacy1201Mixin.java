package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.kylebeep.legacyconnector.util.LegacyCallers;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MisplacedTag1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Block items of 1.13.2 to 1.20.1 mods. Placing: a {@code BlockEntityTag} that names no block entity type cannot be the component, but was loaded into the
 * placed block. Destroying: 1.17 to 1.20.1 spilled the {@code Items} of the tag of any shulker box block's item; 1.21.1 looks at the container component only,
 * which a mod's own shulker box does not have.
 */
@Mixin(BlockItem.class)
public abstract class BlockItemPlacedDataLegacy1201Mixin {
    @Shadow
    public abstract Block getBlock();

    @ModifyExpressionValue(method = "updateCustomBlockEntityTag(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object legacyconnector$placedData(Object data, @Local(argsOnly = true) ItemStack stack) {
        return data instanceof net.minecraft.world.item.component.CustomData component ? MisplacedTag1201.placed(stack, component) : data;
    }

    @Inject(method = "onDestroyed(Lnet/minecraft/world/entity/item/ItemEntity;)V", at = @At("HEAD"))
    private void legacyconnector$spillShulker(ItemEntity entity, CallbackInfo ci) {
        if (!(getBlock() instanceof ShulkerBoxBlock block) || entity.getItem().has(DataComponents.CONTAINER)) return;
        if (!legacyconnector$spilled(LegacyCallers.writtenFor(block.getClass()))) return;
        Iterable<ItemStack> contents = MisplacedTag1201.destroyedContents(entity.getItem());
        if (contents != null) ItemUtils.onContainerDestroyed(entity, contents);
    }

    /** 1.17 added the spilling (read in 1.16.5's and 1.17.1's {@code BlockItem}). */
    private static boolean legacyconnector$spilled(String version) {
        return version.startsWith("1.17") || version.startsWith("1.18") || version.startsWith("1.19") || version.startsWith("1.20");
    }
}
