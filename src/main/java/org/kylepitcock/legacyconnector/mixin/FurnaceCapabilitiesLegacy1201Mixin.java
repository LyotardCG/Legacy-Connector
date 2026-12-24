package org.kylepitcock.legacyconnector.mixin;

import legacyconnector.v1_20_1.Caps1201;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyCapsLifecycle1201;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge 1.20.1's {@code AbstractFurnaceBlockEntity} declared its own {@code getCapability(cap, side)} (its sided item handlers), {@code invalidateCaps()} and
 * {@code reviveCaps()}; 1.20.1 mods inject into them to give furnaces another capability (a fluid handler over the stored experience). NeoForge 1.21.1
 * has none of them, so the layer puts them back ({@code E} rows of {@code mixin-targets.tsv}): {@code getCapability} answers what every block entity
 * answers through the layer (NeoForge's own furnace handlers included), the other two do nothing by themselves and run when the block entity is removed
 * and restored ({@code BlockEntityForgeCapsMixin}). Forge1201Runtime registers the furnace types with NeoForge so that its capability lookups ask this
 * method, which a mod's injection answers.
 */
@Mixin(value = AbstractFurnaceBlockEntity.class, priority = 100)
public abstract class FurnaceCapabilitiesLegacy1201Mixin extends BaseContainerBlockEntity implements LegacyCapsLifecycle1201 {
    protected FurnaceCapabilitiesLegacy1201Mixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        return Caps1201.objectGetCapability(this, cap, side);
    }

    /** Public as in Forge (mods call it); Forge's began with {@code super.invalidateCaps()}, which invalidated all of the block entity's capabilities. */
    public void invalidateCaps() {
        org.kylepitcock.legacyconnector.v1_20_1.migrate.ApiCompat.invalidateCaps(this);
    }

    /** Public as in Forge; Forge's {@code super.reviveCaps()} did nothing a 1.21.1 block entity needs (capabilities have no lifecycle of their own). */
    public void reviveCaps() {
    }

    @Override
    public void legacyconnector$invalidateCaps() {
        invalidateCaps();
    }

    @Override
    public void legacyconnector$reviveCaps() {
        reviveCaps();
    }
}
