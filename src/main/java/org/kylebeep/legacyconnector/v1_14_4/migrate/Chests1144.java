package org.kylebeep.legacyconnector.v1_14_4.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/** 1.14's search for the two halves of a chest and the game's own two callbacks ({@link ChestSearch1144}). */
public final class Chests1144 {
    private Chests1144() {}

    /** {@code ChestBlock.CHEST_COMBINER}: the inventory of the chest or of both halves. */
    public static ChestSearch1144<Container> containers() {
        return new ChestSearch1144<>() {
            @Override
            public Container acceptDouble(ChestBlockEntity first, ChestBlockEntity second) {
                return new CompoundContainer(first, second);
            }

            @Override
            public Container acceptSingle(ChestBlockEntity chest) {
                return chest;
            }
        };
    }

    /** {@code ChestBlock.MENU_PROVIDER_COMBINER}: what opens the chest or both halves as one. */
    public static ChestSearch1144<MenuProvider> menus() {
        return new ChestSearch1144<>() {
            @Override
            public MenuProvider acceptDouble(ChestBlockEntity first, ChestBlockEntity second) {
                return new Both(first, second);
            }

            @Override
            public MenuProvider acceptSingle(ChestBlockEntity chest) {
                return chest;
            }
        };
    }

    private record Both(ChestBlockEntity first, ChestBlockEntity second) implements MenuProvider {
        @Override
        public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
            if (!first.canOpen(player) || !second.canOpen(player)) return null;
            first.unpackLootTable(inventory.player);
            second.unpackLootTable(inventory.player);
            return ChestMenu.sixRows(id, inventory, new CompoundContainer(first, second));
        }

        @Override
        public Component getDisplayName() {
            if (first.hasCustomName()) return first.getDisplayName();
            return second.hasCustomName() ? second.getDisplayName() : Component.translatable("container.chestDouble");
        }
    }

    /** {@code ChestBlock.combineWithNeigbour(state, level, pos, evenIfBlocked, callback)}; null for a blocked chest or no chest. */
    public static Object combine(BlockState state, LevelAccessor level, BlockPos pos, boolean evenIfBlocked, ChestSearch1144<?> callback) {
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest) || !evenIfBlocked && ChestBlock.isChestBlockedAt(level, pos)) return null;
        ChestType type = state.getValue(ChestBlock.TYPE);
        if (type == ChestType.SINGLE) return callback.acceptSingle(chest);
        BlockPos otherPos = pos.relative(ChestBlock.getConnectedDirection(state));
        BlockState other = level.getBlockState(otherPos);
        if (other.is(state.getBlock())) {
            ChestType otherType = other.getValue(ChestBlock.TYPE);
            if (otherType != ChestType.SINGLE && otherType != type && other.getValue(ChestBlock.FACING) == state.getValue(ChestBlock.FACING)) {
                if (!evenIfBlocked && ChestBlock.isChestBlockedAt(level, otherPos)) return null;
                if (level.getBlockEntity(otherPos) instanceof ChestBlockEntity half) {
                    return type == ChestType.RIGHT ? callback.acceptDouble(chest, half) : callback.acceptDouble(half, chest);
                }
            }
        }
        return callback.acceptSingle(chest);
    }
}
