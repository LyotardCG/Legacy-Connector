package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.PoseCheck1201;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's {@code Entity.canEnterPose(Pose)}, the free-space check of a pose change, put back with 1.21.1's body (1.21.1 has it as
 * {@code Player.canPlayerFitWithinBlocksAndEntitiesWhen}, which asks this one: {@code PlayerPose1201Mixin}). Applied before mods' mixins (priority), so a
 * 1.20.1 mod's injection into it has its target ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}).
 */
@Mixin(value = Entity.class, priority = 100)
public abstract class EntityPose1201Mixin implements PoseCheck1201 {
    protected boolean canEnterPose(Pose pose) {
        Entity self = (Entity) (Object) this;
        return self.level().noCollision(self, self.getDimensions(pose).makeBoundingBox(self.position()).deflate(1.0E-7));
    }

    @Override
    public boolean lc$canEnterPose(Pose pose) {
        return canEnterPose(pose);
    }
}
