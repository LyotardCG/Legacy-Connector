package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Camera;
import org.kylebeep.legacyconnector.client.ViewGuard;
import org.spongepowered.asm.mixin.Mixin;

/** The camera's angles after all hooks and events ({@link ViewGuard}). */
@Mixin(value = Camera.class, priority = 3000)
public abstract class CameraViewGuardMixin {
    @WrapMethod(method = "setRotation(FF)V", require = 0)
    private void legacyconnector$usableAngles(float yaw, float pitch, Operation<Void> original) {
        if (ViewGuard.usableAngles(yaw, pitch, 0, (Camera) (Object) this)) original.call(yaw, pitch);
        else original.call(ViewGuard.angle(yaw), ViewGuard.angle(pitch));
    }
}
