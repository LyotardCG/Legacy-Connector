package legacyconnector.v1_12_2.net.minecraft.inventory;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.common.brewing.BrewingRecipeRegistry;

/**
 * The brewing stand GUI's container: three bottles, the ingredient and the fuel over the player's inventory; the stand's two fields (brewing time, fuel)
 * go to the client as window properties. The game's own open brewing stand is seen as one too
 * ({@link org.kylebeep.legacyconnector.v1_12_2.gui.ModernBrewingContainer1122}).
 */
public class ContainerBrewingStand extends Container {
    private final IInventory tileBrewingStand;
    private final Slot slot;
    private int prevBrewTime;
    private int prevFuel;

    public ContainerBrewingStand(InventoryPlayer playerInventory, IInventory tileBrewingStandIn) {
        this.tileBrewingStand = tileBrewingStandIn;
        addSlotToContainer(new Potion(tileBrewingStandIn, 0, 56, 51));
        addSlotToContainer(new Potion(tileBrewingStandIn, 1, 79, 58));
        addSlotToContainer(new Potion(tileBrewingStandIn, 2, 102, 51));
        this.slot = addSlotToContainer(new Ingredient(tileBrewingStandIn, 3, 79, 17));
        addSlotToContainer(new Fuel(tileBrewingStandIn, 4, 17, 17));
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) addSlotToContainer(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
        }
        for (int k = 0; k < 9; ++k) addSlotToContainer(new Slot(playerInventory, k, 8 + k * 18, 142));
    }

    /** The view of an open brewing stand of the game, which adds the game's slots itself. */
    protected ContainerBrewingStand(IInventory stand) {
        this.tileBrewingStand = stand;
        this.slot = null;
    }

    @Override
    public void addListener(IContainerListener listener) {
        super.addListener(listener);
        listener.sendAllWindowProperties(this, tileBrewingStand);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        int brewTime = tileBrewingStand.getField(0);
        int fuel = tileBrewingStand.getField(1);
        for (IContainerListener l : listeners) {
            if (prevBrewTime != brewTime) l.sendWindowProperty(this, 0, brewTime);
            if (prevFuel != fuel) l.sendWindowProperty(this, 1, fuel);
        }
        prevBrewTime = brewTime;
        prevFuel = fuel;
    }

    @Override
    public void updateProgressBar(int id, int data) {
        tileBrewingStand.setField(id, data);
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        return tileBrewingStand.isUsableByPlayer(playerIn);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer playerIn, int index) {
        Slot from = inventorySlots.get(index);
        if (from == null || !from.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = from.getStack();
        ItemStack before = stack.copy();
        boolean moved;
        if (index >= 0 && index <= 4) {
            moved = mergeItemStack(stack, 5, 41, true);
            if (moved) from.onSlotChange(stack, before);
        } else if (slot.isItemValid(stack)) {
            moved = mergeItemStack(stack, 3, 4, false);
        } else if (Potion.canHoldPotion(before) && before.getCount() == 1) {
            moved = mergeItemStack(stack, 0, 3, false);
        } else if (Fuel.isValidBrewingFuel(before)) {
            moved = mergeItemStack(stack, 4, 5, false);
        } else if (index >= 5 && index < 32) {
            moved = mergeItemStack(stack, 32, 41, false);
        } else if (index >= 32 && index < 41) {
            moved = mergeItemStack(stack, 5, 32, false);
        } else {
            moved = mergeItemStack(stack, 5, 41, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) from.putStack(ItemStack.EMPTY);
        else from.onSlotChanged();
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        from.onTake(playerIn, stack);
        return before;
    }

    static class Fuel extends Slot {
        public Fuel(IInventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return isValidBrewingFuel(stack);
        }

        public static boolean isValidBrewingFuel(ItemStack stack) {
            return stack.getItem() == legacyconnector.v1_12_2.net.minecraft.init.Items.BLAZE_POWDER;
        }

        @Override
        public int getSlotStackLimit() {
            return 64;
        }
    }

    static class Ingredient extends Slot {
        public Ingredient(IInventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return BrewingRecipeRegistry.isValidIngredient(stack);
        }

        @Override
        public int getSlotStackLimit() {
            return 64;
        }
    }

    static class Potion extends Slot {
        public Potion(IInventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return canHoldPotion(stack);
        }

        @Override
        public int getSlotStackLimit() {
            return 1;
        }

        /** Tells the mods (through the game's event, which the layer passes on as Forge's) and the brewing advancement. */
        @Override
        public ItemStack onTake(EntityPlayer player, ItemStack stack) {
            if (player instanceof EntityPlayerMP mp) {
                var type = legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.getPotionFromItem(stack);
                if (mp.mcc$player() != null) {
                    net.minecraftforge.event.ForgeEventFactory.onPlayerBrewedPotion(mp.mcc$player(),
                            org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModernLive(stack));
                }
                legacyconnector.v1_12_2.net.minecraft.advancements.CriteriaTriggers.BREWED_POTION.trigger(mp, type);
            }
            super.onTake(player, stack);
            return stack;
        }

        public static boolean canHoldPotion(ItemStack stack) {
            return BrewingRecipeRegistry.isValidInput(stack);
        }
    }
}
