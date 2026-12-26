package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Forge 1.15's {@code BlockEvent.HarvestDropsEvent}. Forge 1.15 still had the class and its {@code ForgeEventFactory.fireBlockHarvesting}, but its patched
 * {@code Block} no longer called it (drops had become loot tables; Forge 1.16 removed both), so a 1.15.2 mod's handler never ran. It is not posted here
 * either: posting it would change drops the mod did not change in 1.15.2.
 */
public class LegacyHarvestDrops1152 extends BlockEvent {
    private final int fortuneLevel;
    private final NonNullList<ItemStack> drops;
    private final boolean isSilkTouching;
    private float dropChance;
    private final Player harvester;

    public LegacyHarvestDrops1152(Level level, BlockPos pos, BlockState state, int fortuneLevel, float dropChance, NonNullList<ItemStack> drops, Player harvester,
                                  boolean isSilkTouching) {
        super(level, pos, state);
        this.fortuneLevel = fortuneLevel;
        this.dropChance = dropChance;
        this.drops = drops;
        this.harvester = harvester;
        this.isSilkTouching = isSilkTouching;
    }

    public int getFortuneLevel() {
        return fortuneLevel;
    }

    public List<ItemStack> getDrops() {
        return drops;
    }

    public boolean isSilkTouching() {
        return isSilkTouching;
    }

    public float getDropChance() {
        return dropChance;
    }

    public void setDropChance(float dropChance) {
        this.dropChance = dropChance;
    }

    public Player getHarvester() {
        return harvester;
    }

    /** Forge 31's {@code BlockEvent.getWorld()}. */
    public net.minecraft.world.level.LevelAccessor getWorld() {
        return getLevel();
    }
}
