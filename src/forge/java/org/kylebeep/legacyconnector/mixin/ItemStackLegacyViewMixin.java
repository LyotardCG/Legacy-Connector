package org.kylebeep.legacyconnector.mixin;

import java.util.Objects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.core.LegacyStackData;
import org.kylebeep.legacyconnector.core.LegacyViewHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The 1.12.2 view of the stack and the data of its capability providers, kept in the stack (see {@link LegacyViewHolder}). A copy starts without a view. */
@Mixin(ItemStack.class)
public abstract class ItemStackLegacyViewMixin implements LegacyViewHolder {
    @Unique
    private static final String legacyconnector$KEY = "legacyconnector:forge_caps_1122";
    @Unique
    private volatile Object legacyconnector$legacyView;
    @Unique
    private volatile Object[] legacyconnector$legacyCaps;
    @Unique
    private volatile CompoundTag legacyconnector$capData;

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

    @Override
    public CompoundTag legacyconnector$capData() {
        return legacyconnector$capData;
    }

    @Override
    public void legacyconnector$capData(CompoundTag data) {
        legacyconnector$capData = data;
    }

    /** Forge 1.12.2 wrote the providers' data out when a stack was copied or saved ({@link LegacyStackData}). */
    @Inject(method = "copy", at = @At("RETURN"))
    private void legacyconnector$copyLegacyCaps(CallbackInfoReturnable<ItemStack> cir) {
        ItemStack self = (ItemStack) (Object) this;
        LegacyStackData.keep(self);
        CompoundTag data = legacyconnector$capData;
        if (data != null && cir.getReturnValue() != self) LegacyStackData.caps(cir.getReturnValue(), data.copy());
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void legacyconnector$saveLegacyCaps(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        LegacyStackData.keep((ItemStack) (Object) this);
        CompoundTag data = legacyconnector$capData;
        if (data != null) tag.put(legacyconnector$KEY, data.copy());
    }

    @Inject(method = "<init>(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("RETURN"))
    private void legacyconnector$readLegacyCaps(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(legacyconnector$KEY, Tag.TAG_COMPOUND)) legacyconnector$capData = tag.getCompound(legacyconnector$KEY).copy();
    }

    /** Forge 1.12.2 merged two stacks only when their providers held the same. */
    @Inject(method = "isSameItemSameTags", at = @At("RETURN"), cancellable = true)
    private static void legacyconnector$compareLegacyCaps(ItemStack stack, ItemStack other, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || stack == other) return;
        LegacyStackData.beforeComparing(stack, other);
        if (!Objects.equals(LegacyStackData.caps(stack), LegacyStackData.caps(other))) cir.setReturnValue(false);
    }
}
