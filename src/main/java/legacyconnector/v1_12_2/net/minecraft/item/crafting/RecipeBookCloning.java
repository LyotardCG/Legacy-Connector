package legacyconnector.v1_12_2.net.minecraft.item.crafting;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.ItemWrittenBook;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;

/** 1.12.2's dynamic book copying: a written book and books with quills make that many copies, one generation further from the original. */
public class RecipeBookCloning extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    @Override
    public boolean matches(InventoryCrafting inv, World worldIn) {
        int blank = 0;
        ItemStack written = ItemStack.EMPTY;
        for (int i = 0; i < inv.getSizeInventory(); ++i) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() == Items.WRITTEN_BOOK) {
                if (!written.isEmpty()) return false;
                written = stack;
            } else if (stack.getItem() == Items.WRITABLE_BOOK) {
                ++blank;
            } else {
                return false;
            }
        }
        return !written.isEmpty() && written.hasTagCompound() && blank > 0;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        int blank = 0;
        ItemStack written = ItemStack.EMPTY;
        for (int i = 0; i < inv.getSizeInventory(); ++i) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() == Items.WRITTEN_BOOK) {
                if (!written.isEmpty()) return ItemStack.EMPTY;
                written = stack;
            } else if (stack.getItem() == Items.WRITABLE_BOOK) {
                ++blank;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (written.isEmpty() || !written.hasTagCompound() || blank < 1 || ItemWrittenBook.getGeneration(written) >= 2) return ItemStack.EMPTY;
        ItemStack copy = new ItemStack(Items.WRITTEN_BOOK, blank);
        NBTTagCompound tag = written.getTagCompound().copy();
        tag.setInteger("generation", ItemWrittenBook.getGeneration(written) + 1);
        copy.setTagCompound(tag);
        if (written.hasDisplayName()) copy.setStackDisplayName(written.getDisplayName());
        return copy;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return ItemStack.EMPTY;
    }

    /** The written book stays. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(InventoryCrafting inv) {
        NonNullList<ItemStack> list = NonNullList.withSize(inv.getSizeInventory(), ItemStack.EMPTY);
        for (int i = 0; i < list.size(); ++i) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.getItem() != Items.WRITTEN_BOOK && !(stack.getItem() instanceof ItemWrittenBook)) continue; // the game's own is no ItemWrittenBook here
            ItemStack kept = stack.copy();
            kept.setCount(1);
            list.set(i, kept);
            break;
        }
        return list;
    }

    @Override
    public boolean isDynamic() {
        return true;
    }

    @Override
    public boolean canFit(int width, int height) {
        return width >= 3 && height >= 3;
    }
}
