package legacyconnector.v1_12_2.net.minecraft.item.crafting;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemDye;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks;
import legacyconnector.v1_12_2.net.minecraftforge.oredict.DyeUtils;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;

/**
 * 1.12.2's dynamic firework recipe: rockets (paper, gunpowder, stars), stars (gunpowder, dyes, a shape, effects) and stars that fade (a star and dyes).
 * {@link #matches} works the result out and keeps it, as the original did.
 */
public class RecipeFireworks extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    private ItemStack resultItem = ItemStack.EMPTY;

    @Override
    public boolean matches(InventoryCrafting inv, World worldIn) {
        resultItem = ItemStack.EMPTY;
        int paper = 0;
        int gunpowder = 0;
        int dyes = 0;
        int stars = 0;
        int effects = 0;
        int shapes = 0;
        for (int i = 0; i < inv.getSizeInventory(); ++i) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            Item item = stack.getItem();
            if (item == Items.GUNPOWDER) ++gunpowder;
            else if (item == Items.FIREWORK_CHARGE) ++stars;
            else if (DyeUtils.isDye(stack)) ++dyes;
            else if (item == Items.PAPER) ++paper;
            else if (item == Items.GLOWSTONE_DUST || item == Items.DIAMOND) ++effects;
            else if (item == Items.FIRE_CHARGE || item == Items.FEATHER || item == Items.GOLD_NUGGET || item == Items.SKULL) ++shapes;
            else return false;
        }
        effects += dyes + shapes;
        if (gunpowder > 3 || paper > 1) return false;
        if (gunpowder >= 1 && paper == 1 && effects == 0) {
            rocket(inv, gunpowder, stars);
            return true;
        }
        if (gunpowder == 1 && paper == 0 && stars == 0 && dyes > 0 && shapes <= 1) {
            star(inv);
            return true;
        }
        return gunpowder == 0 && paper == 0 && stars == 1 && dyes > 0 && dyes == effects && fade(inv);
    }

    private void rocket(InventoryCrafting inv, int gunpowder, int stars) {
        resultItem = new ItemStack(Items.FIREWORKS, 3);
        NBTTagCompound fireworks = new NBTTagCompound();
        if (stars > 0) {
            NBTTagList explosions = new NBTTagList();
            for (int i = 0; i < inv.getSizeInventory(); ++i) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack.getItem() == Items.FIREWORK_CHARGE && stack.hasTagCompound() && stack.getTagCompound().hasKey("Explosion", 10)) {
                    explosions.appendTag(stack.getTagCompound().getCompoundTag("Explosion"));
                }
            }
            fireworks.setTag("Explosions", explosions);
        }
        fireworks.setByte("Flight", (byte) gunpowder);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Fireworks", fireworks);
        resultItem.setTagCompound(tag);
    }

    private void star(InventoryCrafting inv) {
        resultItem = new ItemStack(Items.FIREWORK_CHARGE);
        NBTTagCompound explosion = new NBTTagCompound();
        byte type = 0;
        for (int i = 0; i < inv.getSizeInventory(); ++i) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty() || DyeUtils.isDye(stack)) continue;
            Item item = stack.getItem();
            if (item == Items.GLOWSTONE_DUST) explosion.setBoolean("Flicker", true);
            else if (item == Items.DIAMOND) explosion.setBoolean("Trail", true);
            else if (item == Items.FIRE_CHARGE) type = 1;
            else if (item == Items.FEATHER) type = 4;
            else if (item == Items.GOLD_NUGGET) type = 2;
            else if (item == Items.SKULL) type = 3;
        }
        explosion.setIntArray("Colors", colors(inv));
        explosion.setByte("Type", type);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Explosion", explosion);
        resultItem.setTagCompound(tag);
    }

    private boolean fade(InventoryCrafting inv) {
        for (int i = 0; i < inv.getSizeInventory(); ++i) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.getItem() != Items.FIREWORK_CHARGE) continue;
            resultItem = stack.copy();
            resultItem.setCount(1);
        }
        if (resultItem.isEmpty() || !resultItem.hasTagCompound()) return false;
        NBTTagCompound explosion = resultItem.getTagCompound().getCompoundTag("Explosion");
        if (explosion == null) return false;
        explosion.setIntArray("FadeColors", colors(inv));
        return true;
    }

    private static int[] colors(InventoryCrafting inv) {
        var colors = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (int i = 0; i < inv.getSizeInventory(); ++i) {
            ItemStack stack = inv.getStackInSlot(i);
            if (!stack.isEmpty() && DyeUtils.isDye(stack)) colors.add(ItemDye.DYE_COLORS[DyeUtils.rawDyeDamageFromStack(stack) & 15]);
        }
        return colors.toIntArray();
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        return resultItem.copy();
    }

    @Override
    public ItemStack getRecipeOutput() {
        return resultItem;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(InventoryCrafting inv) {
        NonNullList<ItemStack> list = NonNullList.withSize(inv.getSizeInventory(), ItemStack.EMPTY);
        for (int i = 0; i < list.size(); ++i) list.set(i, ForgeHooks.getContainerItem(inv.getStackInSlot(i)));
        return list;
    }

    @Override
    public boolean isDynamic() {
        return true;
    }

    @Override
    public boolean canFit(int width, int height) {
        return width * height >= 1;
    }
}
