package legacyconnector.vb1_7_3.net.minecraft.screen;

import legacyconnector.vb1_7_3.net.minecraft.block.entity.FurnaceBlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerInventory;
import legacyconnector.vb1_7_3.net.minecraft.inventory.Inventory;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;
import legacyconnector.vb1_7_3.net.minecraft.screen.slot.FurnaceOutputSlot;
import legacyconnector.vb1_7_3.net.minecraft.screen.slot.Slot;

/** Beta 1.7.3 {@code ContainerFurnace}: input, fuel and output, then the player's inventory; tells its listeners the cook and burn times. */
public class FurnaceScreenHandler extends ScreenHandler {
    private FurnaceBlockEntity furnaceBlockEntity;
    private int cookTime;
    private int burnTime;
    private int fuelTime;

    public FurnaceScreenHandler(PlayerInventory inventory, FurnaceBlockEntity furnace) {
        this(inventory, furnace, furnace);
    }

    /** For a view of a modern furnace menu: {@code contents} are the menu's three slots. */
    protected FurnaceScreenHandler(PlayerInventory inventory, FurnaceBlockEntity furnace, Inventory contents) {
        this.furnaceBlockEntity = furnace;
        addSlot(new Slot(contents, 0, 56, 17));
        addSlot(new Slot(contents, 1, 56, 53));
        addSlot(new FurnaceOutputSlot(inventory.player, contents, 2, 116, 35));
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
    }

    @Override
    public void addListener(ScreenHandlerListener listener) {
        super.addListener(listener);
        listener.onPropertyUpdate(this, 0, furnaceBlockEntity.cookTime);
        listener.onPropertyUpdate(this, 1, furnaceBlockEntity.burnTime);
        listener.onPropertyUpdate(this, 2, furnaceBlockEntity.fuelTime);
    }

    @Override
    public void sendContentUpdates() {
        super.sendContentUpdates();
        for (ScreenHandlerListener l : listeners) {
            if (cookTime != furnaceBlockEntity.cookTime) l.onPropertyUpdate(this, 0, furnaceBlockEntity.cookTime);
            if (burnTime != furnaceBlockEntity.burnTime) l.onPropertyUpdate(this, 1, furnaceBlockEntity.burnTime);
            if (fuelTime != furnaceBlockEntity.fuelTime) l.onPropertyUpdate(this, 2, furnaceBlockEntity.fuelTime);
        }
        cookTime = furnaceBlockEntity.cookTime;
        burnTime = furnaceBlockEntity.burnTime;
        fuelTime = furnaceBlockEntity.fuelTime;
    }

    @Override
    public void setProperty(int id, int value) {
        if (id == 0) furnaceBlockEntity.cookTime = value;
        else if (id == 1) furnaceBlockEntity.burnTime = value;
        else if (id == 2) furnaceBlockEntity.fuelTime = value;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return furnaceBlockEntity.canPlayerUse(player);
    }

    @Override
    public ItemStack quickMove(int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasStack()) return null;
        ItemStack stack = slot.getStack(), before = stack.copy();
        if (index == 2) insertItem(stack, 3, 39, true);
        else if (index >= 3 && index < 30) insertItem(stack, 30, 39, false);
        else if (index >= 30 && index < 39) insertItem(stack, 3, 30, false);
        else insertItem(stack, 3, 39, false);
        if (stack.count == 0) slot.setStack(null);
        else slot.markDirty();
        if (stack.count == before.count) return null;
        slot.onTakeItem(stack);
        return before;
    }
}
