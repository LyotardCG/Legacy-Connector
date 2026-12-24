package org.kylepitcock.legacyconnector.v1_10_2.bridge;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.ActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;

/**
 * What a Minecraft 1.10.2 mod needs that 1.11 and 1.12 changed under it, and the target of the loader's {@code transform.Forward1102} pass and of
 * {@code forward/1.10.2/*.tsv} (docs/wiki/Legacy-1.10.2.md).
 *
 * <p><b>The empty-stack rule.</b> 1.10.2 had no empty stack object: an empty slot, an absent held item and "nothing left over" were {@code null}
 * (and a stack whose size reached 0 was removed by the code that noticed). 1.11 introduced {@code ItemStack.EMPTY} and never-null stacks. A 1.10.2
 * jar is therefore translated with two views of the same stack at its boundaries with the shim: <b>inside the mod, empty is null</b> (the mod's own
 * null checks, arrays and fields keep working); <b>inside the shim, empty is {@code EMPTY}</b>. The loader pass converts at every crossing:
 * {@link #out} (shim to mod: an empty stack, and null, becomes null) on every value of type ItemStack a call into the shim returns, on shim fields
 * the mod reads and on the parameters of the mod's overrides of shim methods; {@link #in} (mod to shim: null becomes {@code EMPTY}) on the
 * ItemStack arguments of calls into the shim, on shim fields the mod writes and on the results of the mod's overrides of shim methods.
 * {@link #outResult}/{@link #inResult} do the same for the stack inside an {@code ActionResult}.</p>
 */
public final class Redirects1102 {
    private Redirects1102() {}

    // ------------------------------------------------------------------ the empty-stack rule

    /** Shim to mod: an empty stack is null. */
    public static ItemStack out(ItemStack stack) {
        return stack == null || stack.isEmpty() ? null : stack;
    }

    /** Mod to shim: null is {@code ItemStack.EMPTY}. */
    public static ItemStack in(ItemStack stack) {
        return stack == null ? ItemStack.EMPTY : stack;
    }

    /** Shim to mod, for the stack of an ActionResult a call returned. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ActionResult outResult(ActionResult result) {
        if (result == null || !(result.getResult() instanceof ItemStack s) || !s.isEmpty()) return result;
        return new ActionResult(result.getType(), null);
    }

    /** Mod to shim, for the stack of an ActionResult a 1.10 mod's override returns (null: nothing). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ActionResult inResult(ActionResult result) {
        if (result == null || result.getResult() != null) return result;
        return new ActionResult(result.getType(), ItemStack.EMPTY);
    }

    /** The stack in the hand a 1.10 {@code onItemUse}/{@code onItemRightClick}/{@code onBlockActivated} was given: in 1.11 the hook reads it itself (mod side: null when empty). */
    public static ItemStack heldItem(EntityPlayer player, EnumHand hand) {
        return player == null || hand == null ? null : out(player.getHeldItem(hand));
    }

    /** {@code ItemStack.loadItemStackFromNBT(tag)}: 1.11 made it a constructor; an invalid or empty stack was null. */
    public static ItemStack loadItemStackFromNBT(NBTTagCompound tag) {
        if (tag == null) return null;
        ItemStack stack = new ItemStack(tag);
        return stack.isEmpty() ? null : stack;
    }

    /** 1.10 read {@code mainInventory} and the like as an {@code ItemStack[]}: a snapshot of the slots, empty ones null (writes to the array do not reach the inventory). */
    public static ItemStack[] stackArray(NonNullList<ItemStack> list) {
        if (list == null) return null;
        ItemStack[] out = new ItemStack[list.size()];
        for (int i = 0; i < out.length; i++) out[i] = out(list.get(i));
        return out;
    }

    /** {@code stack.stackSize = n}: 1.11 made the field private. */
    public static void setStackSize(ItemStack stack, int size) {
        stack.setCount(size);
    }

    public static ItemStack[] mainInventory(legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer inv) {
        return stackArray(legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer.mcc$get$mainInventory(inv));
    }

    public static ItemStack[] armorInventory(legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer inv) {
        return stackArray(legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer.mcc$get$armorInventory(inv));
    }

    public static ItemStack[] offHandInventory(legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer inv) {
        return stackArray(legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer.mcc$get$offHandInventory(inv));
    }

    /** The other way: a 1.10 array of stacks (null for empty) as the list 1.11 asks for (e.g. {@code IRecipe.getRemainingItems}). */
    public static NonNullList<ItemStack> nonNullList(ItemStack[] stacks) {
        if (stacks == null) return NonNullList.create();
        NonNullList<ItemStack> list = NonNullList.withSize(stacks.length, ItemStack.EMPTY);
        for (int i = 0; i < stacks.length; i++) list.set(i, in(stacks[i]));
        return list;
    }

    // ------------------------------------------------------------------ list parameters of 1.10 hooks

    /** {@code super.getSubItems(item, tab, list)} of a 1.10 item (the list is a plain {@code List}): the item's default sub-items. */
    public static void superSubItems(Object item, Item ignoredItem, CreativeTabs tab, List<ItemStack> list) {
        NonNullList<ItemStack> target = list instanceof NonNullList<ItemStack> n ? n : NonNullList.create();
        ((Item) item).mcc$defaultSubItems(tab, target);
        if (target != list) list.addAll(target);
    }

    /** {@code super.getSubBlocks(item, tab, list)} of a 1.10 block: the block's default sub-blocks. */
    public static void superSubBlocks(Object block, Item ignoredItem, CreativeTabs tab, List<ItemStack> list) {
        NonNullList<ItemStack> target = list instanceof NonNullList<ItemStack> n ? n : NonNullList.create();
        ((Block) block).mcc$defaultSubBlocks(tab, target);
        if (target != list) list.addAll(target);
    }

    /** A call {@code item.getSubItems(item, tab, list)} on a shim item: 1.11 dropped the item argument and wants a NonNullList. */
    public static void callSubItems(Object item, Item ignoredItem, CreativeTabs tab, List<ItemStack> list) {
        NonNullList<ItemStack> target = list instanceof NonNullList<ItemStack> n ? n : NonNullList.create();
        ((Item) item).mcc$subItemsAnyTab(tab, target);
        if (target != list) list.addAll(target);
    }

    /** A call {@code block.getSubBlocks(item, tab, list)} on a shim block. */
    public static void callSubBlocks(Object block, Item ignoredItem, CreativeTabs tab, List<ItemStack> list) {
        NonNullList<ItemStack> target = list instanceof NonNullList<ItemStack> n ? n : NonNullList.create();
        ((Block) block).getSubBlocks(tab, target);
        if (target != list) list.addAll(target);
    }

    // ------------------------------------------------------------------ World

    /** {@code world.canBlockBePlaced(block, pos, skipCollisionCheck, side, placer, stack)}: 1.11's {@code mayPlace} without the stack. */
    public static boolean canBlockBePlaced(Object world, Block block, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, boolean skipCollisionCheck,
            legacyconnector.v1_12_2.net.minecraft.util.EnumFacing side, legacyconnector.v1_12_2.net.minecraft.entity.Entity placer, ItemStack ignored) {
        return ((legacyconnector.v1_12_2.net.minecraft.world.World) world).mayPlace(block, pos, skipCollisionCheck, side, placer);
    }

    /** {@code world.notifyBlockOfStateChange(pos, block)}: tells the block at the position that a neighbour changed (1.11: {@code neighborChanged(pos, block, fromPos)}). */
    public static void notifyBlockOfStateChange(Object world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, Block block) {
        ((legacyconnector.v1_12_2.net.minecraft.world.World) world).neighborChanged(pos, block, pos);
    }

    // ------------------------------------------------------------------ other calls 1.11 reshaped

    /** 1.11 renamed ENTITY_EXPERIENCE_ORB_TOUCH to ..._PICKUP. */
    public static final legacyconnector.v1_12_2.net.minecraft.util.SoundEvent ENTITY_EXPERIENCE_ORB_TOUCH = legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;

    /** The stack in the hand of any living entity (a block placer is an entity, not always a player). */
    public static ItemStack heldItem(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase entity, EnumHand hand) {
        return entity == null || hand == null ? null : out(entity.getHeldItem(hand));
    }

    /** 1.10 {@code sendStatusMessage(message)}: a message above the hotbar. */
    public static void sendStatusMessage(Object player, legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent message) {
        ((EntityPlayer) player).sendStatusMessage(message, true);
    }

    /** {@code ShapelessOreRecipe.getInput()} was an {@code ArrayList<Object>} (a copy: the recipe's ingredients are the shim's). */
    public static java.util.ArrayList<Object> shapelessInput(Object recipe) {
        return new java.util.ArrayList<>(((legacyconnector.v1_12_2.net.minecraftforge.oredict.ShapelessOreRecipe) recipe).getInput());
    }

    /** {@code tab.displayAllRelevantItems(List)}: the list form of 1.11's NonNullList. */
    public static void displayAllRelevantItems(Object tab, List<ItemStack> list) {
        NonNullList<ItemStack> target = list instanceof NonNullList<ItemStack> n ? n : NonNullList.create();
        ((CreativeTabs) tab).displayAllRelevantItems(target);
        if (target != list) list.addAll(target);
    }

    /** {@code stack.getSubCompound(key, create)}. */
    public static NBTTagCompound getSubCompound(Object stack, String key, boolean create) {
        ItemStack s = (ItemStack) stack;
        return create ? s.getOrCreateSubCompound(key) : s.getSubCompound(key);
    }

    public static boolean isShowAdvancedItemTooltips(Object event) {
        return ((legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.ItemTooltipEvent) event).getFlags().isAdvanced();
    }

    /** {@code ForgeHooks.defaultRecipeGetRemainingItems(inventory)}: an array, null where nothing remains. */
    public static ItemStack[] defaultRecipeGetRemainingItems(legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting inventory) {
        return stackArray(legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks.defaultRecipeGetRemainingItems(inventory));
    }

    public static legacyconnector.v1_12_2.net.minecraftforge.common.BiomeDictionary.Type[] getTypesForBiome(legacyconnector.v1_12_2.net.minecraft.world.biome.Biome biome) {
        return legacyconnector.v1_12_2.net.minecraftforge.common.BiomeDictionary.getTypes(biome).toArray(new legacyconnector.v1_12_2.net.minecraftforge.common.BiomeDictionary.Type[0]);
    }

    // ------------------------------------------------------------------ skeleton, zombie and guardian types (1.11 split them into classes)

    private static final String MONSTER = "legacyconnector.v1_12_2.net.minecraft.entity.monster.";

    /** {@code skeleton.getSkeletonType()}: derived from the entity class. */
    public static legacyconnector.v1_12_2.net.minecraft.entity.monster.SkeletonType getSkeletonType(Object skeleton) {
        if (skeleton instanceof legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityWitherSkeleton) return legacyconnector.v1_12_2.net.minecraft.entity.monster.SkeletonType.WITHER;
        if (skeleton instanceof legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityStray) return legacyconnector.v1_12_2.net.minecraft.entity.monster.SkeletonType.STRAY;
        return legacyconnector.v1_12_2.net.minecraft.entity.monster.SkeletonType.NORMAL;
    }

    /** {@code skeleton.setSkeletonType(type)}: an entity cannot change its class, so this does nothing (a mod spawns the right class instead). */
    public static void setSkeletonType(Object skeleton, legacyconnector.v1_12_2.net.minecraft.entity.monster.SkeletonType type) {
    }

    public static legacyconnector.v1_12_2.net.minecraft.entity.monster.ZombieType getZombieType(Object zombie) {
        if (zombie instanceof legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityHusk) return legacyconnector.v1_12_2.net.minecraft.entity.monster.ZombieType.HUSK;
        if (zombie instanceof legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombieVillager v)
            return legacyconnector.v1_12_2.net.minecraft.entity.monster.ZombieType.ofProfession(v.getProfession());
        return legacyconnector.v1_12_2.net.minecraft.entity.monster.ZombieType.NORMAL;
    }

    public static void setZombieType(Object zombie, legacyconnector.v1_12_2.net.minecraft.entity.monster.ZombieType type) {
    }

    public static boolean isZombieVillager(Object zombie) {
        return zombie instanceof legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombieVillager;
    }

    public static boolean isElder(Object guardian) {
        return guardian instanceof legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityElderGuardian;
    }

    public static void setElder(Object guardian, boolean elder) {
    }

    // ------------------------------------------------------------------ banners

    /** {@code EnumBannerPattern.getPatternID()}: the short pattern hash, 1.11's {@code BannerPattern.getHashname()}. */
    public static String bannerPatternId(Object pattern) {
        return ((legacyconnector.v1_12_2.net.minecraft.tileentity.BannerPattern) pattern).getHashname();
    }

    /** {@code banner.setItemValues(stack)}: the 1.10 form without the "is the item a pattern" flag. */
    public static void bannerSetItemValues(Object banner, ItemStack stack) {
        ((legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityBanner) banner).setItemValues(stack, false);
    }

    /** {@code TileEntityBanner.setBaseColorAndPatterns(tag, baseColor, patterns)}: writes the banner NBT (Base, Patterns). */
    public static void setBaseColorAndPatterns(NBTTagCompound tag, int baseColor, legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList patterns) {
        tag.setInteger("Base", baseColor);
        if (patterns != null) tag.setTag("Patterns", patterns);
    }
}
