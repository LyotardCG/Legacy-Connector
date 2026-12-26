package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ItemStackNbt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A stack that was read (the stack codecs, the stream codec and the item argument of commands make theirs with this constructor; {@code copy} does not):
 * a hosted item's own {@code verifyTagAfterLoad} is asked, as 1.20.1's reading constructor did. Before that, old data an earlier build of the layer left in
 * the custom data goes where 1.21.1 reads it (a dropped machine's contents).
 */
@Mixin(ItemStack.class)
public abstract class ItemStackVerifyTagLegacy1201Mixin {
    @Inject(method = "<init>(Lnet/minecraft/core/Holder;ILnet/minecraft/core/component/DataComponentPatch;)V", at = @At("TAIL"))
    private void legacyconnector$verifyTag(Holder<?> item, int count, DataComponentPatch components, CallbackInfo ci) {
        org.kylebeep.legacyconnector.v1_20_1.migrate.MisplacedTag1201.read((ItemStack) (Object) this);
        ItemStackNbt.verifyRead((ItemStack) (Object) this);
    }
}
