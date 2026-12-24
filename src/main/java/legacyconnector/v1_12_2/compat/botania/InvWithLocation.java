package legacyconnector.v1_12_2.compat.botania;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.items.IItemHandler;
import org.kylepitcock.legacyconnector.core.crossversion.CrossVersion;

/**
 * 1.12.2 Botania's {@code vazkii.botania.api.corporea.InvWithLocation} (an inventory's item handler, world and position), for 1.12.2 add-ons on
 * 1.7.10 Botania, whose corporea network hands plain {@code IInventory}s around: {@link #of} wraps one (the world and position of its tile), its
 * {@link #handler} reads and takes the 1.7.10 inventory's stacks, and it converts back to that inventory ({@link #install}, registered by
 * {@code BotaniaFills}: an add-on's {@code IWrappedInventory.getWrappedObject()} answers the 1.7.10 inventory to 1.7.10 Botania).
 */
public class InvWithLocation {
    public final IItemHandler handler;
    public final World world;
    public final BlockPos pos;
    /** The 1.7.10 inventory this one stands for, or null for one an add-on made itself. */
    public final legacyconnector.v1_7_10.net.minecraft.inventory.IInventory mcc$legacy;

    public InvWithLocation(IItemHandler handler, World world, BlockPos pos) {
        this(handler, world, pos, null);
    }

    private InvWithLocation(IItemHandler handler, World world, BlockPos pos, legacyconnector.v1_7_10.net.minecraft.inventory.IInventory legacy) {
        this.handler = handler;
        this.world = world;
        this.pos = pos;
        this.mcc$legacy = legacy;
    }

    /** A 1.7.10 inventory (or an InvWithLocation) as an InvWithLocation; null stays null. */
    public static InvWithLocation of(Object value) {
        if (value == null || value instanceof InvWithLocation) return (InvWithLocation) value;
        var inv = (legacyconnector.v1_7_10.net.minecraft.inventory.IInventory) value;
        World world = null;
        BlockPos pos = BlockPos.ORIGIN;
        if (inv instanceof legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity tile) {
            var legacyWorld = tile.getWorldObj();
            if (legacyWorld != null) world = (World) CrossVersion.convert(legacyWorld, World.class);
            pos = new BlockPos(tile.xCoord, tile.yCoord, tile.zCoord);
        }
        return new InvWithLocation(new Handler(inv), world, pos, inv);
    }

    /** Converts back to the 1.7.10 inventory where 1.7.10 code takes one. */
    public static void install() {
        CrossVersion.registerUnwrap(InvWithLocation.class, v -> {
            InvWithLocation i = (InvWithLocation) v;
            return i.mcc$legacy;
        });
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof InvWithLocation other && other.world == world && other.pos.equals(pos);
    }

    @Override
    public int hashCode() {
        return pos.hashCode();
    }

    /** 1.12.2's item handler over a 1.7.10 inventory (Forge's {@code InvWrapper}, stacks converted between the versions). */
    private record Handler(legacyconnector.v1_7_10.net.minecraft.inventory.IInventory inv) implements IItemHandler {
        private static ItemStack up(legacyconnector.v1_7_10.net.minecraft.item.ItemStack s) {
            if (s == null) return ItemStack.EMPTY;
            Object out = CrossVersion.convert(s, ItemStack.class);
            return out == null ? ItemStack.EMPTY : (ItemStack) out;
        }

        private static legacyconnector.v1_7_10.net.minecraft.item.ItemStack down(ItemStack s) {
            if (s == null || s.isEmpty()) return null;
            return (legacyconnector.v1_7_10.net.minecraft.item.ItemStack) CrossVersion.convert(s, legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class);
        }

        @Override
        public int getSlots() {
            return inv.getSizeInventory();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return up(inv.getStackInSlot(slot));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack == null || stack.isEmpty()) return ItemStack.EMPTY;
            var incoming = down(stack);
            if (incoming == null || !inv.isItemValidForSlot(slot, incoming)) return stack;
            ItemStack here = getStackInSlot(slot);
            int limit = Math.min(inv.getInventoryStackLimit(), stack.getMaxStackSize());
            if (!here.isEmpty()) {
                if (!ItemStack.areItemsEqual(here, stack) || !ItemStack.areItemStackTagsEqual(here, stack)) return stack;
                limit -= here.getCount();
            }
            if (limit <= 0) return stack;
            int moved = Math.min(limit, stack.getCount());
            if (!simulate) {
                ItemStack merged = (here.isEmpty() ? stack : here).copy();
                merged.setCount((here.isEmpty() ? 0 : here.getCount()) + moved);
                inv.setInventorySlotContents(slot, down(merged));
                inv.markDirty();
            }
            if (moved == stack.getCount()) return ItemStack.EMPTY;
            ItemStack rest = stack.copy();
            rest.setCount(stack.getCount() - moved);
            return rest;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0) return ItemStack.EMPTY;
            ItemStack here = getStackInSlot(slot);
            if (here.isEmpty()) return ItemStack.EMPTY;
            int taken = Math.min(amount, here.getCount());
            if (simulate) {
                ItemStack out = here.copy();
                out.setCount(taken);
                return out;
            }
            ItemStack out = up(inv.decrStackSize(slot, taken));
            inv.markDirty();
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            return inv.getInventoryStackLimit();
        }
    }
}
