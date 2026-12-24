package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * 1.20.1's {@code FrostWalkerEnchantment} over {@link LegacyEnchantment}: the costs, maximum level and rules of the original, and its static
 * {@code onEntityMoved(entity, level, pos, enchantmentLevel)}, which turned still water under the entity into frosted ice. In 1.21.1 the vanilla enchantment is
 * data (a {@code location_changed} effect), which freezes the water; the view of {@code minecraft:frost_walker} has this class, so a mod's mixin of the old
 * class applies here, and when one changed {@code onEntityMoved} the game calls it where 1.20.1 did ({@link LegacyEnchantmentViews#changedBlock}).
 */
public class LegacyFrostWalkerEnchantment extends LegacyEnchantment {
    public LegacyFrostWalkerEnchantment(Rarity rarity, EquipmentSlot... slots) {
        super(rarity, LegacyEnchantmentCategory.ARMOR_FEET, slots);
    }

    @Override
    public int getMinCost(int level) {
        if (mcc$isView()) return super.getMinCost(level);
        return level * 10;
    }

    @Override
    public int getMaxCost(int level) {
        if (mcc$isView()) return super.getMaxCost(level);
        return getMinCost(level) + 15;
    }

    @Override
    public boolean isTreasureOnly() {
        if (mcc$isView()) return super.isTreasureOnly();
        return true;
    }

    @Override
    public int getMaxLevel() {
        if (mcc$isView()) return super.getMaxLevel();
        return 2;
    }

    @Override
    protected boolean checkCompatibility(LegacyEnchantment other) {
        if (mcc$isView()) return super.checkCompatibility(other);
        return super.checkCompatibility(other) && !LegacyVanillaEnchantments.is(other, "depth_strider");
    }

    public static void onEntityMoved(LivingEntity living, Level level, BlockPos pos, int enchantmentLevel) {
        if (!living.onGround()) return;
        BlockState frosted = Blocks.FROSTED_ICE.defaultBlockState();
        int radius = Math.min(16, 2 + enchantmentLevel);
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-radius, -1, -radius), pos.offset(radius, -1, radius))) {
            if (!p.closerToCenterThan(living.position(), radius)) continue;
            above.set(p.getX(), p.getY() + 1, p.getZ());
            if (!level.getBlockState(above).isAir()) continue;
            BlockState state = level.getBlockState(p);
            boolean sourceWater = state.is(Blocks.WATER) && state.getValue(LiquidBlock.LEVEL) == 0;
            if (sourceWater && frosted.canSurvive(level, p) && level.isUnobstructed(frosted, p, CollisionContext.empty())) {
                level.setBlockAndUpdate(p, frosted);
                level.scheduleTick(p, Blocks.FROSTED_ICE, Mth.nextInt(living.getRandom(), 60, 120));
            }
        }
    }
}
