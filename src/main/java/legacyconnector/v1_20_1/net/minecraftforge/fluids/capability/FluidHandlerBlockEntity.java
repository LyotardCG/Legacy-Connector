package legacyconnector.v1_20_1.net.minecraftforge.fluids.capability;

import legacyconnector.v1_20_1.ForgeApi1201;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ForgeCapabilities;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ICapabilityProvider;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.kylebeep.legacyconnector.v1_16_5.migrate.BlockEntity1165;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MigrateContext;

/**
 * Forge's {@code FluidHandlerBlockEntity} (1.16.5 to 1.18.2: {@code TileFluidHandler}; NeoForge removed it): a block entity with one tank of a bucket, saved
 * in its own tag and offered on every side. A subclass may put another tank in the field, so the capability reads it when asked.
 */
public class FluidHandlerBlockEntity extends BlockEntity implements ICapabilityProvider {
    protected FluidTank tank = new FluidTank(FluidType.BUCKET_VOLUME);
    private final LazyOptional<IFluidHandler> holder = LazyOptional.of(() -> tank);

    public FluidHandlerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** 1.16.5's constructor: the place is the one the factory recorded ({@link BlockEntity1165}). */
    public FluidHandlerBlockEntity(BlockEntityType<?> type) {
        this(type, BlockEntity1165.pos(type), BlockEntity1165.state(type));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        MigrateContext.remember(registries);
        ForgeApi1201.tankRead(tank, tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        MigrateContext.remember(registries);
        ForgeApi1201.tankWrite(tank, tag);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) return holder.cast();
        return ICapabilityProvider.super.getCapability(cap, side);
    }
}
