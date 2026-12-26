package legacyconnector.v1_12_2.latefixture.steps;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The hooks a 1.12.2 mod has on the living entity (#717), as the loader hands them over. */
@Mixin(EntityLivingBase.class)
public abstract class LivingStepsMixin {
    @Shadow
    protected abstract float applyArmorCalculations(DamageSource source, float amount);

    @Inject(method = "frostWalk", at = @At("HEAD"))
    private void steps$walk(BlockPos pos, CallbackInfo ci) {
        System.out.println(pos);
    }

    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
    private void steps$totem(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (source == null) cir.setReturnValue(true);
    }

    @Redirect(method = "damageEntity", at = @At(value = "INVOKE",
            target = "Llegacyconnector/v1_12_2/net/minecraft/entity/EntityLivingBase;applyArmorCalculations(Llegacyconnector/v1_12_2/net/minecraft/util/DamageSource;F)F"))
    private float steps$armour(EntityLivingBase self, DamageSource source, float amount) {
        return amount * 0.5F + applyArmorCalculations(source, amount * 0.5F);
    }
}
