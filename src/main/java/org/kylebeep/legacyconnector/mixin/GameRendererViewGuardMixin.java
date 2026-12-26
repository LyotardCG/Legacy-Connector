package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import org.kylebeep.legacyconnector.client.ViewGuard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What the frame's field of view and projection are after all hooks ({@link ViewGuard}). Late priority: it wraps the other mods' hooks. */
@Mixin(value = GameRenderer.class, priority = 3000)
public abstract class GameRendererViewGuardMixin {
    @Shadow @Final Minecraft minecraft;
    @Shadow private float zoom;
    @Shadow private float fov;
    @Shadow private float oldFov;

    @Shadow public abstract float getDepthFar();

    @WrapMethod(method = "getFov", require = 0)
    private double legacyconnector$usableFov(Camera camera, float partialTick, boolean useFovSetting, Operation<Double> original) {
        double answered = original.call(camera, partialTick, useFovSetting);
        return ViewGuard.usableFov(answered) ? answered : ViewGuard.fov(answered, useFovSetting ? minecraft.options.fov().get() : 70.0, fov, oldFov);
    }

    @WrapMethod(method = "getProjectionMatrix", require = 0)
    private Matrix4f legacyconnector$usableProjection(double angle, Operation<Matrix4f> original) {
        Matrix4f answered = original.call(angle);
        return ViewGuard.usable(answered) ? answered : ViewGuard.projection(answered, angle, minecraft.options.fov().get(), zoom, getDepthFar());
    }

    @Inject(method = "bobView", at = @At("HEAD"), require = 0)
    private void legacyconnector$usableBob(PoseStack pose, float partialTick, CallbackInfo ci) {
        if (minecraft.getCameraEntity() instanceof Player player) ViewGuard.walkBob(player);
    }
}
