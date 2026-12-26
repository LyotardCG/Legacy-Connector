package legacyconnector.vb1_7_3.net.minecraft.block.entity;

import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.inventory.Inventory;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;
import legacyconnector.vb1_7_3.net.minecraft.nbt.NbtCompound;
import legacyconnector.vb1_7_3.net.minecraft.nbt.NbtList;
import legacyconnector.vb1_7_3.net.minecraft.recipe.SmeltingRecipeManager;

/**
 * Beta 1.7.3 {@code TileEntityFurnace}: input slot 0, fuel slot 1, output slot 2; it burns fuel and smelts an item every 200 ticks (mods
 * subclass it for their own furnaces). For a vanilla furnace it is a view ({@code BlockEntityViewsB173}): the slots are the modern
 * furnace's, the burn and cook times are read when the view is made, and what a mod changes is written back on {@link #markDirty()};
 * the modern furnace keeps doing the smelting, so a view's {@link #tick()} does nothing.
 */
public class FurnaceBlockEntity extends BlockEntity implements Inventory {
    public ItemStack[] inventory = new ItemStack[3];
    public int burnTime;
    public int fuelTime;
    public int cookTime;
    /** The times last read from the modern furnace a view shows: only fields a mod changed since are written back. */
    public int mcc$seenBurn, mcc$seenFuel, mcc$seenCook;

    public FurnaceBlockEntity() {}

    private boolean mcc$view() {
        return mcc$host instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
    }

    @Override public void markDirty(){if(!mcc$view()){super.markDirty();return;}if(!org.kylebeep.legacyconnector.vb1_7_3.WorldGenWritesB173.generation())super.markDirty();org.kylebeep.legacyconnector.vb1_7_3.BlockEntityViewsB173.flush(this);}

    @Override
    public int size() {
        return inventory.length;
    }

    @Override
    public ItemStack getStack(int slot) {
        return slot >= 0 && slot < inventory.length ? inventory[slot] : null;
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack s = getStack(slot);
        if (s == null) return null;
        ItemStack taken;
        if (s.count <= amount) {
            taken = s;
            inventory[slot] = null;
        } else {
            taken = s.split(amount);
            if (s.count == 0) inventory[slot] = null;
        }
        markDirty();
        return taken;
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= inventory.length) return;
        inventory[slot] = stack;
        if (stack != null && stack.count > getMaxCountPerStack()) stack.count = getMaxCountPerStack();
        markDirty();
    }

    @Override
    public String getName() {
        return "Furnace";
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        NbtList items = nbt.getList("Items");
        inventory = new ItemStack[size()];
        for (int i = 0; i < items.size(); i++) {
            NbtCompound item = (NbtCompound) items.get(i);
            int slot = item.getByte("Slot");
            if (slot >= 0 && slot < inventory.length) inventory[slot] = new ItemStack(item);
        }
        burnTime = nbt.getShort("BurnTime");
        cookTime = nbt.getShort("CookTime");
        fuelTime = getFuelTime(inventory[1]);
    }

    @Override
    public void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putShort("BurnTime", (short) burnTime);
        nbt.putShort("CookTime", (short) cookTime);
        NbtList items = new NbtList();
        for (int i = 0; i < inventory.length; i++) {
            if (inventory[i] == null) continue;
            NbtCompound item = new NbtCompound();
            item.putByte("Slot", (byte) i);
            inventory[i].writeNbt(item);
            items.add(item);
        }
        nbt.put("Items", items);
    }

    @Override
    public int getMaxCountPerStack() {
        return 64;
    }

    /** The cook arrow's length for a bar of {@code scale} pixels. */
    public int getCookTimeDelta(int scale) {
        return cookTime * scale / 200;
    }

    /** The flame's height for a bar of {@code scale} pixels. */
    public int getFuelTimeDelta(int scale) {
        if (fuelTime == 0) fuelTime = 200;
        return burnTime * scale / fuelTime;
    }

    public boolean isBurning() {
        return burnTime > 0;
    }

    @Override
    public void tick() {
        if (mcc$view()) return;
        boolean wasBurning = burnTime > 0;
        boolean changed = false;
        if (burnTime > 0) burnTime--;
        if (world == null || !world.isRemote) {
            if (burnTime == 0 && canAcceptRecipeOutput()) {
                fuelTime = burnTime = getFuelTime(inventory[1]);
                if (burnTime > 0) {
                    changed = true;
                    if (inventory[1] != null && --inventory[1].count == 0) inventory[1] = null;
                }
            }
            if (isBurning() && canAcceptRecipeOutput()) {
                if (++cookTime == 200) {
                    cookTime = 0;
                    craftRecipe();
                    changed = true;
                }
            } else {
                cookTime = 0;
            }
            if (wasBurning != burnTime > 0) changed = true;
        }
        if (changed) markDirty();
    }

    private boolean canAcceptRecipeOutput() {
        if (inventory[0] == null) return false;
        ItemStack result = SmeltingRecipeManager.getInstance().craft(inventory[0].itemId);
        if (result == null) return false;
        if (inventory[2] == null) return true;
        if (!inventory[2].isItemEqual(result)) return false;
        if (inventory[2].count < getMaxCountPerStack() && inventory[2].count < inventory[2].getMaxCount()) return true;
        return inventory[2].count < result.getMaxCount();
    }

    /** Smelts one input item into the output slot. */
    public void craftRecipe() {
        if (!canAcceptRecipeOutput()) return;
        ItemStack result = SmeltingRecipeManager.getInstance().craft(inventory[0].itemId);
        if (inventory[2] == null) inventory[2] = result.copy();
        else if (inventory[2].itemId == result.itemId) inventory[2].count++;
        if (--inventory[0].count <= 0) inventory[0] = null;
    }

    /** Beta's fuel table (wooden blocks, sticks, coal, lava buckets, saplings), then the fuels mods added through ModLoader. */
    private int getFuelTime(ItemStack stack) {
        return mcc$fuelTime(stack);
    }

    /** The rule of {@link #getFuelTime}, for the game's own furnaces as well ({@code ItemEventsB173}). */
    public static int mcc$fuelTime(ItemStack stack) {
        if (stack == null) return 0;
        int id = stack.itemId;
        if (id < 256 && id >= 0 && Block.BLOCKS[id] != null && Block.BLOCKS[id].material == Material.WOOD) return 300;
        if (id == 280) return 100;
        if (id == 263) return 1600;
        if (id == 327) return 20000;
        if (id == 6) return 100;
        return legacyconnector.vb1_7_3.net.minecraft.src.ModLoader.AddAllFuel(id);
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        if (world != null && world.getBlockEntity(x, y, z) != this) return false;
        return player.getSquaredDistance(x + 0.5, y + 0.5, z + 0.5) <= 64.0;
    }
}
