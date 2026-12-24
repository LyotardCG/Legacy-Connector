package org.kylepitcock.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.kylepitcock.legacyconnector.v1_16_5.compat.AstralCollision1165;
import org.kylepitcock.legacyconnector.mixinplugin.OnlyWithMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MOD COMPAT (Astral Sorcery 1.16.5): the successors of its two collision coremods' places, see {@link AstralCollision1165}.
 * <p>Applies beside a mod that overwrites {@code collideBoundingBox} (Lithium's collision mixin, priority 1000): Mixin refuses an injector of the same
 * priority into a method another mixin merged, so this one ranks above it, and both hooks are optional (Lithium's body never calls
 * {@code collectColliders}; the extra boxes join its entity collisions instead, {@code AstralCollisionLithium1165Mixin}, which reads the movement
 * kept at the head; the return value is wrapped on both paths). The colliders are changed with
 * {@code @ModifyExpressionValue}, not {@code @WrapOperation}: a wrap of a call another mixin also wraps goes through a generated bridge, which
 * read the {@code @Local} movement from a slot the bridge does not have ({@code VerifyError: Bad local variable type} at bootstrap, #701).
 */
@OnlyWithMod("astralsorcery")
@Mixin(value = Entity.class, priority = 1100)
public abstract class AstralCollision1165Mixin {
    private static final String LITHIUM_COLLIDE = "lithium$CollideMovement(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;Lcom/llamalad7/mixinextras/sugar/ref/LocalBooleanRef;)Lnet/minecraft/world/phys/Vec3;";
    private static final String COLLIDE = "collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;";

    @ModifyExpressionValue(method = COLLIDE, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;collectColliders(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Ljava/util/List;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"), require = 0)
    private static List<VoxelShape> legacyconnector$astralVoxelCollision(List<VoxelShape> colliders, @Local(argsOnly = true) Entity entity,
            @Local(argsOnly = true) Vec3 movement, @Local(argsOnly = true) AABB box) {
        // the area collectColliders was asked about: vanilla passes box.expandTowards(movement)
        return AstralCollision1165.withExtraBoxes(colliders, entity, movement, box.expandTowards(movement));
    }

    @Inject(method = COLLIDE, at = @At("HEAD"), require = 0)
    private static void legacyconnector$astralKeepMovement(CallbackInfoReturnable<Vec3> cir, @Local(argsOnly = true) Vec3 movement) {
        AstralCollision1165.enter(movement);
    }

    @ModifyReturnValue(method = COLLIDE, at = @At("RETURN"), require = 0)
    private static Vec3 legacyconnector$astralEntityCollision(Vec3 allowed, @Local(argsOnly = true) Entity entity, @Local(argsOnly = true) Vec3 movement) {
        return AstralCollision1165.leave(allowed, entity, movement);
    }

    // Lithium's own movement method (merged into Entity by its collision mixin): its collideBoundingBox calls it, and its redirect in
    // Entity.collide calls it directly, so a player's movement never passes collideBoundingBox there. The same two hooks; nested calls wrap once.
    @Inject(method = LITHIUM_COLLIDE, at = @At("HEAD"), require = 0, remap = false)
    private static void legacyconnector$astralKeepMovementLithium(CallbackInfoReturnable<Vec3> cir, @Local(argsOnly = true) Vec3 movement) {
        AstralCollision1165.enter(movement);
    }

    @ModifyReturnValue(method = LITHIUM_COLLIDE, at = @At("RETURN"), require = 0, remap = false)
    private static Vec3 legacyconnector$astralEntityCollisionLithium(Vec3 allowed, @Local(argsOnly = true) Entity entity, @Local(argsOnly = true) Vec3 movement) {
        return AstralCollision1165.leave(allowed, entity, movement);
    }
}
