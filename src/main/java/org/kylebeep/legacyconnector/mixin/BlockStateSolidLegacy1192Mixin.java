package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyMaterial1192;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Materials1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A state whose material a mod of 1.19.2 or older chose ({@link Materials1192#given}) is solid and stops movement as that material says; 1.21.1 works both out
 * from the collision shape. The two differ for a cobweb's and a bamboo sapling's material and for mods' own ones.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateSolidLegacy1192Mixin {
    /** 0: as the game answers (from solid), 1: stops movement, 2: does not. Kept because height maps and fluids ask very often. */
    @Unique private byte legacyconnector$motion;

    @Inject(method = "calculateSolid()Z", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$materialOfState(CallbackInfoReturnable<Boolean> cir) {
        LegacyMaterial1192 given = Materials1192.given((BlockBehaviour.BlockStateBase) (Object) this);
        legacyconnector$motion = (byte) (given == null || given.blocksMotion() == given.isSolid() ? 0 : given.blocksMotion() ? 1 : 2);
        if (given != null) cir.setReturnValue(given.isSolid());
    }

    @ModifyReturnValue(method = "blocksMotion", at = @At("RETURN"))
    private boolean legacyconnector$motionOfMaterial(boolean original) {
        return legacyconnector$motion == 0 ? original : legacyconnector$motion == 1;
    }
}
