package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

/**
 * Stands in for {@code AbstractProjectileDispenseBehavior} up to 1.15.2, whose {@code getProjectile} gave the interface {@link LegacyProjectile1152}: a mod's
 * entity need not be one of the game's projectiles. (Later versions: {@code LegacyProjectileDispenseBehavior}.)
 */
public abstract class LegacyProjectileDispense1152 extends DefaultDispenseItemBehavior {
    @Override
    public ItemStack execute(BlockSource source, ItemStack stack) {
        Level level = source.level();
        Position position = DispenserBlock.getDispensePosition(source);
        Direction direction = source.state().getValue(DispenserBlock.FACING);
        LegacyProjectile1152 projectile = getProjectile(level, position, stack);
        projectile.shoot(direction.getStepX(), direction.getStepY() + 0.1F, direction.getStepZ(), getPower(), getUncertainty());
        level.addFreshEntity((Entity) projectile);
        stack.shrink(1);
        return stack;
    }

    @Override
    protected void playSound(BlockSource source) {
        source.level().levelEvent(1002, source.pos(), 0);
    }

    protected abstract LegacyProjectile1152 getProjectile(Level level, Position position, ItemStack stack);

    protected float getUncertainty() {
        return 6.0F;
    }

    protected float getPower() {
        return 1.1F;
    }
}
