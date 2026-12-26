package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.kylebeep.legacyconnector.v1_7_10.client.CoremodClientSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook sites (generic, {@code CoremodSites.Client.PROJECTION_TURN} and {@code VIEW_SHIFT}): 1.7.10 coremods drew GL transforms into
 * {@code EntityRenderer.setupCameraTransform} right after {@code gluPerspective} and right after the view bob. 1.21's {@code renderLevel} builds the
 * same chain: the projection matrix, then the hurt and bob transforms multiplied into it. The first place turns the projection matrix the level is
 * drawn with (not the hand's, which 1.7.10 set up apart); the second follows {@code bobView} (called only while view bobbing is on, as 1.7.10's
 * {@code setupViewBobbing}). A no-op without such a hook. Client only.
 *
 * <p>{@code CoremodSites.Client.VIEW_BOB_DISTANCE} and {@code VIEW_BOB_AMOUNT}: 1.7.10 coremods passed values of {@code setupViewBobbing} through hooks
 * (the walked distance, the sway factor 0.5, the bob height); 1.21's {@code bobView} computes the bob the same way, with the same reads.</p>
 *
 * <p>Above the default priority: a mod's {@code @Overwrite} of {@code bobView} (spb-revamped) is a merged method, and Mixin lets only a mixin of a
 * higher priority inject into one. At the same priority the whole {@code GameRenderer} failed to load, whatever {@code require} says.</p>
 */
@CoremodHook
@Mixin(value = GameRenderer.class, priority = 1100)
public abstract class GameRendererViewHookMixin {
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GameRenderer;getProjectionMatrix(D)Lorg/joml/Matrix4f;"), require = 0)
    private Matrix4f legacyconnector$coremodProjectionTurn(GameRenderer self, double fov, Operation<Matrix4f> original) {
        Matrix4f projection = original.call(self, fov);
        if (!CoremodSites.Client.PROJECTION_TURN.listed()) return projection;
        Matrix4f turn = CoremodClientSites.drawnBy(CoremodSites.Client.PROJECTION_TURN, Minecraft.getInstance().getFrameTime());
        return turn == null ? projection : projection.mul(turn);
    }

    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GameRenderer;bobView(Lcom/mojang/blaze3d/vertex/PoseStack;F)V"), require = 0)
    private void legacyconnector$coremodViewShift(GameRenderer self, PoseStack pose, float partialTick, Operation<Void> original) {
        original.call(self, pose, partialTick);
        if (!CoremodSites.Client.VIEW_SHIFT.listed()) return;
        Matrix4f shift = CoremodClientSites.drawnBy(CoremodSites.Client.VIEW_SHIFT, partialTick);
        if (shift != null) pose.last().pose().mul(shift);
    }

    @ModifyExpressionValue(method = "bobView", at = {
            @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Player;walkDist:F", opcode = org.objectweb.asm.Opcodes.GETFIELD),
            @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Player;walkDistO:F", opcode = org.objectweb.asm.Opcodes.GETFIELD)},
            require = 0)
    private float legacyconnector$coremodBobDistance(float distance, PoseStack pose, float partialTick) {
        if (!CoremodSites.Client.VIEW_BOB_DISTANCE.listed() || !(Minecraft.getInstance().getCameraEntity() instanceof Player player)) return distance;
        return CoremodSites.Client.viewBob(CoremodSites.Client.VIEW_BOB_DISTANCE, player, distance, partialTick);
    }

    @ModifyExpressionValue(method = "bobView", at = {
            @At(value = "CONSTANT", args = "floatValue=0.5F"),
            @At(value = "INVOKE", target = "Ljava/lang/Math;abs(F)F", ordinal = 0)},
            require = 0)
    private float legacyconnector$coremodBobAmount(float value, PoseStack pose, float partialTick) {
        if (!CoremodSites.Client.VIEW_BOB_AMOUNT.listed() || !(Minecraft.getInstance().getCameraEntity() instanceof Player player)) return value;
        return CoremodSites.Client.viewBob(CoremodSites.Client.VIEW_BOB_AMOUNT, player, value, partialTick);
    }
}
