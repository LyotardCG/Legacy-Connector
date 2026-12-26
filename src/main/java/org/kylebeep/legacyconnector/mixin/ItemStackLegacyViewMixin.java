package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.core.LegacyStackData;
import org.kylebeep.legacyconnector.core.LegacyViewHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The 1.12.2 view of the stack, kept in the stack (see {@link LegacyViewHolder}). A copy of the stack starts without one. */
@Mixin(ItemStack.class)
public abstract class ItemStackLegacyViewMixin implements LegacyViewHolder {
    @Unique
    private volatile Object legacyconnector$legacyView;
    @Unique
    private volatile Object[] legacyconnector$legacyCaps;

    @Override
    public Object legacyconnector$legacyView() {
        return legacyconnector$legacyView;
    }

    @Override
    public void legacyconnector$legacyView(Object view) {
        legacyconnector$legacyView = view;
    }

    @Override
    public Object[] legacyconnector$legacyCaps() {
        return legacyconnector$legacyCaps;
    }

    @Override
    public void legacyconnector$legacyCaps(Object[] caps) {
        legacyconnector$legacyCaps = caps;
    }

    /** Forge 1.12.2 wrote the providers' data out when a stack was copied or saved ({@link LegacyStackData}). */
    @Inject(method = {"copy", "transmuteCopy(Lnet/minecraft/world/level/ItemLike;I)Lnet/minecraft/world/item/ItemStack;",
            "save(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/Tag;",
            "save(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/Tag;)Lnet/minecraft/nbt/Tag;"}, at = @At("HEAD"))
    private void legacyconnector$keepLegacyCaps(CallbackInfoReturnable<?> cir) {
        LegacyStackData.keep((ItemStack) (Object) this);
    }

    /** Forge 1.12.2 merged two stacks only when their providers held the same. */
    @Inject(method = "isSameItemSameComponents", at = @At("HEAD"))
    private static void legacyconnector$compareLegacyCaps(ItemStack stack, ItemStack other, CallbackInfoReturnable<Boolean> cir) {
        LegacyStackData.beforeComparing(stack, other);
    }

    @Inject(method = "hashItemAndComponents", at = @At("HEAD"))
    private static void legacyconnector$hashLegacyCaps(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        LegacyStackData.keep(stack);
    }
}
