package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import org.kylepitcock.legacyconnector.core.GravityHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * The gravity constant of the entities that have it in their own tick, through {@link GravityHooks} (0.04 of items, blocks, TNT and carts, 0.03 of
 * experience, 0.05 of arrows).
 * shortcut: boats, llama spit, shulker bullets and the fishing hook keep their gravity; add them when a coremod that changes gravity is played.
 */
@Mixin({ItemEntity.class, FallingBlockEntity.class, PrimedTnt.class, ExperienceOrb.class, AbstractMinecart.class, AbstractArrow.class})
public abstract class GravityHookMixin {
    @ModifyConstant(method = "tick", constant = {@Constant(doubleValue = -0.04), @Constant(doubleValue = -0.03)}, require = 0)
    private double legacyconnector$coremodGravity(double value) {
        return -GravityHooks.apply((Entity) (Object) this, -value);
    }

    /** The arrow subtracts its constant (the float 0.05 as a double). */
    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 0.05000000074505806), require = 0)
    private double legacyconnector$coremodArrowGravity(double value) {
        return GravityHooks.apply((Entity) (Object) this, value);
    }
}
