package org.kylepitcock.legacyconnector.mixin;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesCollision;
import org.spongepowered.asm.mixin.Mixin;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;

/**
 * Coremod hook site (generic, {@code CoremodSites.COLLISION_BOXES}): 1.7.10 coremods took {@code World.getCollidingBoundingBoxes} over. The modern game asks
 * the level for the collision shapes of the blocks in a region ({@code getBlockCollisions}); the hook's boxes are those shapes. Mixin 0.8.5 (Forge 1.20.1)
 * cannot inject into {@code CollisionGetter}'s default method, so the level overrides it with 1.20.1's body plus the hook. A no-op without such a hook.
 */
@CoremodHook
@Mixin(Level.class)
public abstract class CollisionGetterHookMixin {
    public Iterable<VoxelShape> getBlockCollisions(Entity entity, AABB region) {
        Level level = (Level) (Object) this;
        if (CoremodSites.COLLISION_BOXES.listed()) {
            List<VoxelShape> shapes = CoremodSites.collisionShapes(level, entity, region);
            if (shapes != null) return CoremodSitesCollision.withExtraBoxes(level, entity, region, shapes);
        }
        Iterable<VoxelShape> own = () -> new BlockCollisions<>(level, entity, region, false, (pos, shape) -> shape);
        // boxes 1.7.10 coremods added after the blocks' own
        return CoremodSitesCollision.EXTRA_BOXES.listed() ? CoremodSitesCollision.withExtraBoxes(level, entity, region, own) : own;
    }
}
