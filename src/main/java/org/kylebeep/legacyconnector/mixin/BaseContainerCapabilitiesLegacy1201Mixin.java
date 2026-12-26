package org.kylebeep.legacyconnector.mixin;

import legacyconnector.v1_20_1.Caps1201;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge 1.19.2/1.20.1's {@code BaseContainerBlockEntity} declared its own {@code getCapability(cap, side)}: the item handler capability answered by an
 * unsided {@code InvWrapper} of the container. A 1.19.2/1.20.1 mod injects into it to give a container of its own its faces instead (it answers
 * {@code super.getCapability}, {@code BlockEntity}'s, so pipes go through the container's {@code WorldlyContainer} rules). NeoForge 1.21.1 has no such
 * method, so the layer puts it back ({@code E} row of {@code mixin-targets.tsv}) with the body every block entity has through the layer, the container
 * default included (Caps1201); a {@code super.getCapability} naming {@code BlockEntity} skips that default
 * ({@link Caps1201#superBlockEntityGetCapability}).
 */
@Mixin(value = BaseContainerBlockEntity.class, priority = 100)
public abstract class BaseContainerCapabilitiesLegacy1201Mixin extends BlockEntity {
    protected BaseContainerCapabilitiesLegacy1201Mixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        return Caps1201.objectGetCapability(this, cap, side);
    }
}
