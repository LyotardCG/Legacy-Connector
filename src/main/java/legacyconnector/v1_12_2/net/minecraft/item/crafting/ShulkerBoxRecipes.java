package legacyconnector.v1_12_2.net.minecraft.item.crafting;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockShulkerBox;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.oredict.DyeUtils;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;

/** 1.12.2's dynamic shulker box recipe. */
public class ShulkerBoxRecipes {
    /** A shulker box and a dye: the box in that colour, with all it holds. */
    public static class ShulkerBoxColoring extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
        private static boolean mcc$box(ItemStack stack) {
            return Block.getBlockFromItem(stack.getItem()) instanceof BlockShulkerBox;
        }

        @Override
        public boolean matches(InventoryCrafting inv, World worldIn) {
            int boxes = 0;
            int dyes = 0;
            for (int i = 0; i < inv.getSizeInventory(); ++i) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack.isEmpty()) continue;
                if (mcc$box(stack)) {
                    ++boxes;
                } else {
                    if (!DyeUtils.isDye(stack)) return false;
                    ++dyes;
                }
                if (dyes > 1 || boxes > 1) return false;
            }
            return boxes == 1 && dyes == 1;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack box = ItemStack.EMPTY;
            ItemStack dye = ItemStack.EMPTY;
            for (int i = 0; i < inv.getSizeInventory(); ++i) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack.isEmpty()) continue;
                if (mcc$box(stack)) box = stack;
                else if (DyeUtils.isDye(stack)) dye = stack;
            }
            ItemStack result = BlockShulkerBox.getColoredItemStack(DyeUtils.colorFromStack(dye).get());
            if (box.hasTagCompound()) result.setTagCompound(box.getTagCompound().copy());
            return result;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return ItemStack.EMPTY;
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(InventoryCrafting inv) {
            NonNullList<ItemStack> list = NonNullList.withSize(inv.getSizeInventory(), ItemStack.EMPTY);
            for (int i = 0; i < list.size(); ++i) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack.getItem().hasContainerItem()) list.set(i, new ItemStack(stack.getItem().getContainerItem()));
            }
            return list;
        }

        @Override
        public boolean isDynamic() {
            return true;
        }

        @Override
        public boolean canFit(int width, int height) {
            return width * height >= 2;
        }
    }
}
