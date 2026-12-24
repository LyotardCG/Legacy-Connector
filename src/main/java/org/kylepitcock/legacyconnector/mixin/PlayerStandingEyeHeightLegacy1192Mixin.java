package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.19.2's {@code Player.getStandingEyeHeight(pose, dimensions)} (1.20.5 moved the eye height into {@code EntityDimensions}), put back so 1.19.2 mods'
 * injections into it still have a target ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}). It answers 1.19.2's eye height of the pose (not the
 * dimensions', which a mod may have scaled); {@code EyeHeight1192} asks it where 1.21.1 builds a living entity's dimensions.
 */
@Mixin(value = Player.class, priority = 100)
public abstract class PlayerStandingEyeHeightLegacy1192Mixin {
    public float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return org.kylepitcock.legacyconnector.v1_19_2.migrate.EyeHeight1192.standard(pose);
    }
}
