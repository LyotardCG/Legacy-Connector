package org.kylebeep.legacyconnector.mixin;

import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ItemStackNbt;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyNbtHooks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.20.1's {@code ItemStack(CompoundTag)}, which made a stack from its saved form, put back as a method so legacy injections into it still have a target
 * ({@code K} row of {@code forward/1.20.1/mixin-targets.tsv}); applied before mods' mixins (priority). It is called on every stack 1.21.1 parses from NBT.
 */
@Mixin(value = ItemStack.class, priority = 100)
public abstract class LegacyItemStackLoadedMixin implements LegacyNbtHooks1201.Loaded {
    @Override
    public void lc$loaded(CompoundTag tag) {
    }

    @Inject(method = "parse", at = @At("RETURN"))
    private static void legacyconnector$loaded(HolderLookup.Provider provider, Tag tag, CallbackInfoReturnable<Optional<ItemStack>> cir) {
        cir.getReturnValue().ifPresent(stack -> ItemStackNbt.loaded(stack, provider));
    }
}
