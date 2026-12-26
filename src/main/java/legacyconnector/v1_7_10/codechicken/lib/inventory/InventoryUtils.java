package legacyconnector.v1_7_10.codechicken.lib.inventory;

import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.IInventory;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryLargeChest;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagList;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityChest;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection;

/** CodeChickenLib's item stack and inventory helpers. */
public class InventoryUtils {
    /** The stack's real damage (a negative value of an item without subtypes counts as 0). */
    public static int actualDamage(ItemStack stack) {
        return stack.getHasSubtypes() || stack.getMaxStackSize() > 0 ? Math.max(stack.getItemDamage(), 0) : 0;
    }

    public static ItemStack copyStack(ItemStack stack, int quantity) {
        if (stack == null) return null;
        stack = stack.copy();
        ItemStack.mcc$set$stackSize(stack, quantity);
        return stack;
    }

    public static ItemStack newItemStack(Item item, int quantity, int damage) {
        return new ItemStack(item, quantity, damage);
    }

    /** Same item, damage and tag. */
    public static boolean areStacksIdentical(ItemStack a, ItemStack b) {
        if (a == null || b == null) return a == b;
        return a.isItemEqual(b) && ItemStack.areItemStackTagsEqual(a, b);
    }

    /** Whether the two stacks could be merged into one (same item, damage and tag; either may be null). */
    public static boolean canStack(ItemStack a, ItemStack b) {
        return a == null || b == null || (a.isItemEqual(b) && ItemStack.areItemStackTagsEqual(a, b) && a.isStackable());
    }

    /** How many of the added items the stack has room for; nothing is changed. */
    public static int incrStackSize(ItemStack base, int addition) {
        return Math.max(0, Math.min(addition, base.getMaxStackSize() - ItemStack.mcc$get$stackSize(base)));
    }

    public static int incrStackSize(ItemStack base, ItemStack addition) {
        return canStack(base, addition) ? incrStackSize(base, ItemStack.mcc$get$stackSize(addition)) : 0;
    }

    public static int getInsertibleQuantity(IInventory inv, ItemStack stack) {
        return getInsertibleQuantity(new InventoryRange(inv), stack);
    }

    /** How many items like the stack's the slots of the range have room for. */
    public static int getInsertibleQuantity(InventoryRange inv, ItemStack stack) {
        int quantity = 0;
        stack = copyStack(stack, Integer.MAX_VALUE);
        for (int slot : inv.slots) quantity += fitStackInSlot(inv, slot, stack);
        return quantity;
    }

    public static int fitStackInSlot(IInventory inv, int slot, ItemStack stack) {
        return fitStackInSlot(new InventoryRange(inv), slot, stack);
    }

    /** How many items of the stack fit into the slot; an empty slot takes as many as the inventory allows. */
    public static int fitStackInSlot(InventoryRange inv, int slot, ItemStack stack) {
        ItemStack base = inv.inv.getStackInSlot(slot);
        if (!canStack(base, stack) || !inv.canInsertItem(slot, stack)) return 0;
        int limit = inv.inv.getInventoryStackLimit();
        int fit = base == null ? limit : incrStackSize(base, limit - ItemStack.mcc$get$stackSize(base));
        return Math.min(fit, ItemStack.mcc$get$stackSize(stack));
    }

    public static int insertItem(IInventory inv, ItemStack stack, boolean simulate) {
        return insertItem(new InventoryRange(inv), stack, simulate);
    }

    /** As {@link #insertItem(InventoryRange, ItemStack, boolean)}, through one side of the inventory. */
    public static int insertItem(IInventory inv, ItemStack stack, boolean simulate, int side) {
        return insertItem(new InventoryRange(inv, side), stack, simulate);
    }

    /** Puts the stack into the range, first onto stacks already there; returns how many items were left over. The stack itself is not changed. */
    public static int insertItem(InventoryRange inv, ItemStack stack, boolean simulate) {
        int left = ItemStack.mcc$get$stackSize(stack);
        for (boolean empty : new boolean[] {false, true}) {
            for (int slot : inv.slots) {
                if (left <= 0) return 0;
                ItemStack in = inv.inv.getStackInSlot(slot);
                if ((in == null) != empty) continue;
                int fit = fitStackInSlot(inv, slot, copyStack(stack, left));
                if (fit <= 0) continue;
                left -= fit;
                if (simulate) continue;
                if (in == null) {
                    in = copyStack(stack, fit);
                } else {
                    ItemStack.mcc$set$stackSize(in, ItemStack.mcc$get$stackSize(in) + fit);
                }
                inv.inv.setInventorySlotContents(slot, in);
            }
        }
        return left;
    }

    /** The slot's own stack if it may be taken out, else null. */
    public static ItemStack getExtractableStack(InventoryRange inv, int slot) {
        ItemStack stack = inv.inv.getStackInSlot(slot);
        return stack != null && inv.canExtractItem(slot, stack) ? stack : null;
    }

    public static ItemStack getExtractableStack(IInventory inv, int slot) {
        return getExtractableStack(new InventoryRange(inv), slot);
    }

    /** The inventory of the block at the position (both halves of a double chest), or null. */
    public static IInventory getInventory(World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityChest chest) return getChest(chest);
        return tile instanceof IInventory inv ? inv : null;
    }

    public static final ForgeDirection[] chestSides = {ForgeDirection.WEST, ForgeDirection.EAST, ForgeDirection.NORTH, ForgeDirection.SOUTH};

    public static IInventory getChest(TileEntityChest chest) {
        World world = chest.getWorldObj();
        for (ForgeDirection side : chestSides) {
            int x = chest.xCoord + side.offsetX, y = chest.yCoord + side.offsetY, z = chest.zCoord + side.offsetZ;
            if (world.getBlock(x, y, z) == chest.getBlockType() && world.getTileEntity(x, y, z) instanceof TileEntityChest other) {
                return new InventoryLargeChest("container.chestDouble", other, chest);
            }
        }
        return chest;
    }

    public static int stackSize(IInventory inv, int slot) {
        ItemStack stack = inv.getStackInSlot(slot);
        return stack == null ? 0 : ItemStack.mcc$get$stackSize(stack);
    }

    /** A closed window's inventory without a block: the player drops what is in it. */
    public static void dropOnClose(EntityPlayer player, IInventory inv) {
        for (int slot = 0; slot < inv.getSizeInventory(); slot++) {
            ItemStack stack = inv.getStackInSlotOnClosing(slot);
            if (stack != null) player.dropPlayerItemWithRandomChoice(stack, false);
        }
    }

    public static ItemStack newItemStack(Item item, int size, int damage, NBTTagCompound tag) {
        ItemStack stack = new ItemStack(item, size, damage);
        stack.setTagCompound(tag);
        return stack;
    }

    public static NBTTagList writeItemStacksToTag(ItemStack[] items) {
        return writeItemStacksToTag(items, 64);
    }

    /** One tag per stack with its "Slot"; where stacks can be larger than a byte ({@code maxQuantity}) also with its "Quantity". */
    public static NBTTagList writeItemStacksToTag(ItemStack[] items, int maxQuantity) {
        NBTTagList list = new NBTTagList();
        for (int slot = 0; slot < items.length; slot++) {
            if (items[slot] == null) continue;
            NBTTagCompound tag = new NBTTagCompound();
            tag.setShort("Slot", (short) slot);
            items[slot].writeToNBT(tag);
            int size = ItemStack.mcc$get$stackSize(items[slot]);
            if (maxQuantity > Short.MAX_VALUE) tag.setInteger("Quantity", size);
            else if (maxQuantity > Byte.MAX_VALUE) tag.setShort("Quantity", (short) size);
            list.appendTag(tag);
        }
        return list;
    }

    /** Drops the stack with the small random push of a broken block's drops. */
    public static void dropItem(ItemStack stack, World world, Vector3 at) {
        EntityItem item = new EntityItem(world, at.x, at.y, at.z, stack);
        Entity.mcc$set$motionX(item, world.rand.nextGaussian() * 0.05);
        Entity.mcc$set$motionY(item, world.rand.nextGaussian() * 0.05 + 0.2);
        Entity.mcc$set$motionZ(item, world.rand.nextGaussian() * 0.05);
        world.spawnEntityInWorld(item);
    }

    /** Uses up one item of the slot: an item with a container (a bucket of something) leaves its container there. */
    public static void consumeItem(IInventory inv, int slot) {
        ItemStack stack = inv.getStackInSlot(slot);
        if (stack == null) return;
        Item item = stack.getItem();
        if (item != null && item.hasContainerItem(stack)) inv.setInventorySlotContents(slot, item.getContainerItem(stack));
        else inv.decrStackSize(slot, 1);
    }

    /** Takes the slot's stack out of the inventory and returns it. */
    public static ItemStack getStackInSlotOnClosing(IInventory inv, int slot) {
        ItemStack stack = inv.getStackInSlot(slot);
        inv.setInventorySlotContents(slot, null);
        return stack;
    }

    /** Reads stacks written with a "Slot" short each (and the library's "Quantity" for stacks larger than a byte) into the array. */
    public static void readItemStacksFromTag(ItemStack[] items, NBTTagList tagList) {
        for (int i = 0; i < tagList.tagCount(); i++) {
            NBTTagCompound tag = tagList.getCompoundTagAt(i);
            int slot = tag.getShort("Slot");
            if (slot < 0 || slot >= items.length) continue;
            items[slot] = ItemStack.loadItemStackFromNBT(tag);
            if (items[slot] != null && tag.hasKey("Quantity")) ItemStack.mcc$set$stackSize(items[slot], tag.getInteger("Quantity"));
        }
    }

    /** Takes up to {@code amount} items out of the slot. Inventories implement their own method with this one, so it only uses the slot's get and set. */
    public static ItemStack decrStackSize(IInventory inv, int slot, int amount) {
        ItemStack stack = inv.getStackInSlot(slot);
        if (stack == null) return null;
        ItemStack taken = stack;
        if (ItemStack.mcc$get$stackSize(stack) <= amount) {
            stack = null;
        } else {
            taken = stack.splitStack(amount);
            if (ItemStack.mcc$get$stackSize(stack) == 0) stack = null;
        }
        inv.setInventorySlotContents(slot, stack);
        inv.markDirty();
        return taken;
    }

    public static void dropItem(ItemStack stack, World world, double x, double y, double z) {
        if (stack == null || ItemStack.mcc$get$stackSize(stack) <= 0) return;
        world.spawnEntityInWorld(new EntityItem(world, x, y, z, stack));
    }
}
