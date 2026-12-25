package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Predicate;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_12_2.client.CoremodSitesR8A1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook sites (generic) of 1.21's GameRenderer:
 * <ul>
 * <li>{@code CoremodSitesR8A1122.NAUSEA}: 1.12.2 coremods turned the camera after EntityRenderer.setupCameraTransform (nausea wobble, view bobbing);
 * renderLevel multiplies the view transform (hurt tilt, bobbing) into the projection, so the hooks change that transform
 * before the projection is set.</li>
 * <li>{@code CoremodSitesR8A1122.PICK_RAY}: 1.12.2 coremods answered the start and end of the crosshair's entity ray in EntityRenderer.getMouseOver; pick
 * computes the end (Vec3.add) and searches entities along the ray (ProjectileUtil.getEntityHitResult).</li>
 * </ul>
 * A no-op without such hooks.
 */
@CoremodHook
@Mixin(GameRenderer.class)
public abstract class GameRendererHook1122r8AMixin {
    @Shadow private int tick;

    /** The projection renderLevel starts its matrix with: what follows it in that matrix is the view transform. */
    @org.spongepowered.asm.mixin.Unique private final Matrix4f legacyconnector$projection = new Matrix4f();

    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPoseMatrix(Lorg/joml/Matrix4f;)V", ordinal = 0),
            require = 0)
    private void legacyconnector$coremodWorldPassProjection(PoseStack pose, Matrix4f projection, Operation<Void> original) {
        legacyconnector$projection.set(projection);
        original.call(pose, projection);
    }

    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;resetProjectionMatrix(Lorg/joml/Matrix4f;)V"),
            require = 0)
    private void legacyconnector$coremodWorldPassCamera(GameRenderer self, Matrix4f matrix, Operation<Void> original, @Local(argsOnly = true) float partialTick) {
        if (CoremodSitesR8A1122.NAUSEA.listed() || CoremodSitesR8A1122.CAMERA_END.listed()) {
            Matrix4f view = legacyconnector$projection.invert(new Matrix4f()).mul(matrix);
            Matrix4f changed = CoremodSitesR8A1122.worldPassTransform(view, partialTick, tick);
            if (changed != null) matrix.set(legacyconnector$projection).mul(changed); // in place: the level renderer gets the same matrix
        }
        original.call(self, matrix);
    }

    @WrapOperation(method = "pick(F)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"), require = 0)
    private Vec3 legacyconnector$coremodPickRayEnd(Vec3 eye, double x, double y, double z, Operation<Vec3> original) {
        Vec3 end = original.call(eye, x, y, z);
        return CoremodSitesR8A1122.PICK_RAY.listed() ? CoremodSitesR8A1122.pickEnd(end, end.distanceTo(eye)) : end;
    }

    @WrapOperation(method = "pick(F)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"),
            require = 0)
    private EntityHitResult legacyconnector$coremodPickRayStart(Entity shooter, Vec3 start, Vec3 end, AABB box, Predicate<Entity> filter, double distanceSqr,
            Operation<EntityHitResult> original) {
        if (CoremodSitesR8A1122.PICK_RAY.listed()) {
            Vec3 from = CoremodSitesR8A1122.pickStart(start);
            if (from != start) {
                // the answered ray can leave the box vanilla built around the look ray
                return original.call(shooter, from, end, box.minmax(new AABB(from, end).inflate(1.0)), filter, distanceSqr);
            }
        }
        return original.call(shooter, start, end, box, filter, distanceSqr);
    }
}
