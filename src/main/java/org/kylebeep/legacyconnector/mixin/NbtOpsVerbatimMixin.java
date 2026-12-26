package org.kylebeep.legacyconnector.mixin;

import com.mojang.serialization.DynamicOps;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NBT converted to NBT stays as it is. 1.21.1 saves the custom data of a stack through a codec whose ops wrap the NBT ones, and rebuilds the tag value by value
 * on the way: a list of ints, bytes or longs comes back as an array. The versions the layer hosts wrote the stack's tag as it was, so a mod that reads its own
 * list ({@code getList(key, TAG_INT)}) found none after a reload. Ops with NBT values take a copy instead (a copy, because the saved form may be written while
 * the stack's tag changes).
 */
@Mixin(NbtOps.class)
public abstract class NbtOpsVerbatimMixin {
    @Inject(method = "convertTo(Lcom/mojang/serialization/DynamicOps;Lnet/minecraft/nbt/Tag;)Ljava/lang/Object;", at = @At("HEAD"), cancellable = true)
    private <U> void legacyconnector$verbatim(DynamicOps<U> ops, Tag tag, CallbackInfoReturnable<Object> cir) {
        if (ops.empty() instanceof Tag) cir.setReturnValue(tag.copy());
    }
}
