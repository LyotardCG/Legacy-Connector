package org.kylebeep.legacyconnector.forge.compat.capabilities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** NeoForge 1.21.1's {@code Capabilities} tokens and queries on Forge 1.20.1's capabilities. */
public final class Capabilities {
    private Capabilities() {}

    public static final class ItemHandler {
        public static final BlockCapability<IItemHandler, Direction> BLOCK = new BlockCapability<>(ForgeCapabilities.ITEM_HANDLER);
        public static final ItemCapability<IItemHandler, Void> ITEM = new ItemCapability<>(ForgeCapabilities.ITEM_HANDLER);
    }

    public static final class EnergyStorage {
        public static final BlockCapability<IEnergyStorage, Direction> BLOCK = new BlockCapability<>(ForgeCapabilities.ENERGY);
        public static final ItemCapability<IEnergyStorage, Void> ITEM = new ItemCapability<>(ForgeCapabilities.ENERGY);
    }

    public static final class FluidHandler {
        public static final BlockCapability<IFluidHandler, Direction> BLOCK = new BlockCapability<>(ForgeCapabilities.FLUID_HANDLER);
        public static final ItemCapability<IFluidHandlerItem, Void> ITEM = new ItemCapability<>(ForgeCapabilities.FLUID_HANDLER_ITEM);
    }

    /** {@code level.getCapability(cap, pos, side)}: the block entity's capability there, or null (Forge has no block-only capabilities). */
    public static <T> @Nullable T block(Level level, BlockCapability<T, ?> cap, BlockPos pos, @Nullable Direction side) {
        if (level == null || !level.isLoaded(pos)) return null;
        var be = level.getBlockEntity(pos);
        return be == null ? null : be.getCapability(cap.forge(), side).orElse(null);
    }

    /** {@code stack.getCapability(cap)}. */
    public static <T> @Nullable T item(ItemStack stack, ItemCapability<T, ?> cap) {
        return stack == null || stack.isEmpty() ? null : stack.getCapability(cap.forge()).orElse(null);
    }
}
