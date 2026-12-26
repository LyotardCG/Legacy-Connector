package legacyconnector.v1_12_2.latefixture.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import legacyconnector.v1_12_2.latefixture.LateTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** One handler of each kind MixinExtras completes after the mixins are applied, two of them with a captured parameter. */
@Mixin(LateTarget.class)
public class LateTargetMixin {
    @WrapOperation(method = "shoot", at = @At(value = "INVOKE", target = "Llegacyconnector/v1_12_2/latefixture/LateTarget;launch(DD)V"))
    private void late$wrap(LateTarget self, double x, double y, Operation<Void> original, @Local(argsOnly = true) Object shooter) {
        LateTarget.LOG.append("wrap ").append(shooter).append(';');
        original.call(self, x, y);
    }

    @ModifyExpressionValue(method = "shoot", at = @At(value = "INVOKE", target = "Llegacyconnector/v1_12_2/latefixture/LateTarget;speed()F"))
    private float late$value(float value, @Local(argsOnly = true) float velocity) {
        return value + 10.0F * velocity;
    }

    @WrapWithCondition(method = "shoot", at = @At(value = "INVOKE", target = "Llegacyconnector/v1_12_2/latefixture/LateTarget;tail(Ljava/lang/String;)V"))
    private boolean late$condition(LateTarget self, String who) {
        LateTarget.LOG.append("condition ").append(who).append(';');
        return false;
    }

    @Inject(method = "shoot", at = @At("HEAD"))
    private void late$head(CallbackInfo ci, @Local(argsOnly = true) LocalRef<Object> shooter) {
        shooter.set("<" + shooter.get() + ">");
    }
}
