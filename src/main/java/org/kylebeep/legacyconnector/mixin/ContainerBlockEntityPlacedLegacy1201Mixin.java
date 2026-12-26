package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.LockCode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.util.LegacyCallers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * After a placed block loaded its item's block entity data, 1.21.1 applies the item's components, and a container takes the missing container, lock and name
 * components as "empty": the items, the lock and the name just loaded were gone. In 1.14.4 to 1.20.1 placing only loaded the data. A container of a
 * translated mod therefore takes the components the item has and keeps the rest.
 */
@Mixin(BaseContainerBlockEntity.class)
public abstract class ContainerBlockEntityPlacedLegacy1201Mixin extends BlockEntity {
    private ContainerBlockEntityPlacedLegacy1201Mixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Shadow
    private LockCode lockKey;
    @Shadow
    private Component name;

    @WrapOperation(method = "applyImplicitComponents", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity$DataComponentInput;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private Object legacyconnector$keepName(BlockEntity.DataComponentInput input, DataComponentType<?> type, Operation<Object> original) {
        Object value = original.call(input, type);
        return value == null && type == DataComponents.CUSTOM_NAME && LegacyCallers.fromTranslatedJar(getClass()) ? name : value;
    }

    @WrapOperation(method = "applyImplicitComponents", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity$DataComponentInput;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object legacyconnector$keepLock(BlockEntity.DataComponentInput input, DataComponentType<?> type, Object none, Operation<Object> original) {
        return original.call(input, type, type == DataComponents.LOCK && LegacyCallers.fromTranslatedJar(getClass()) ? lockKey : none);
    }

    @WrapOperation(method = "applyImplicitComponents", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/component/ItemContainerContents;copyInto(Lnet/minecraft/core/NonNullList;)V"))
    private void legacyconnector$keepItems(ItemContainerContents contents, NonNullList<ItemStack> items, Operation<Void> original) {
        // the default handed out for a missing component is this very object
        if (contents != ItemContainerContents.EMPTY || !LegacyCallers.fromTranslatedJar(getClass())) original.call(contents, items);
    }
}
