package org.kylepitcock.legacyconnector.mixin.compat;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.kylepitcock.legacyconnector.mixinplugin.OnlyWithMod;
import org.kylepitcock.legacyconnector.v1_16_5.compat.AstralCollision1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MOD COMPAT (Astral Sorcery 1.16.5 beside Lithium): Lithium's collision mixin overwrites {@code Entity.collideBoundingBox} and never calls
 * {@code collectColliders}, where {@link AstralCollision1165Mixin} adds the mod's extra boxes (the Aevitas mantle's walkable air). Lithium adds a
 * movement's entity collisions once, here, and collides with them on every axis after the blocks: the extra boxes join them. Applies only with
 * Lithium (its class) and Astral Sorcery ({@link OnlyWithMod}).
 */
@OnlyWithMod("astralsorcery")
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.lithium.common.entity.LithiumEntityCollisions", remap = false)
public abstract class AstralCollisionLithium1165Mixin {
    @Inject(method = "appendEntityCollisions", at = @At("TAIL"), require = 0, remap = false)
    private static void legacyconnector$astralExtraBoxes(List<VoxelShape> collisions, Level level, Entity entity, AABB area, CallbackInfo ci) {
        AstralCollision1165.appendForLithium(collisions, entity, area);
    }
}
