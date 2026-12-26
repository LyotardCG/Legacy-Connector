package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylebeep.legacyconnector.v1_14_4.migrate.Placed1144;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A 1.13 or 1.14 mod's block entity is told its position after its level, as a chunk did then ({@link Placed1144}). */
@Mixin(BlockEntity.class)
public abstract class BlockEntitySetPosition1144Mixin {
    @Inject(method = "setLevel", at = @At("RETURN"), require = 0)
    private void legacyconnector$setPosition(Level level, CallbackInfo ci) {
        if (this instanceof Placed1144 own && Placed1144.ASKED.get(getClass())) own.setPosition(((BlockEntity) (Object) this).getBlockPos());
    }
}
