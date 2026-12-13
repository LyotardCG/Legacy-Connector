package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CollisionBoxes1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.12.2's {@code Entity.move} gathered its collision boxes through {@code World.getCollisionBoxes}, which posted {@code GetCollisionBoxesEvent}:
 * the boxes a mod's handler adds there (walking on a fluid's surface, solid ropes) collide with the moving entity here too. A no-op while no
 * 1.12.2 handler listens.
 */
@Mixin(Entity.class)
public abstract class EntityCollisionBoxes1122Mixin {
    @ModifyExpressionValue(method = "collide", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"),
            require = 0)
    private List<VoxelShape> legacyconnector$legacyCollisionBoxes(List<VoxelShape> shapes, @Local(argsOnly = true) Vec3 movement) {
        return CollisionBoxes1122.extend((Entity) (Object) this, movement, shapes);
    }
}
