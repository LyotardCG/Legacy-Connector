package legacyconnector.vb1_7_3.net.minecraft.screen;

import legacyconnector.vb1_7_3.net.minecraft.block.entity.DispenserBlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.inventory.Inventory;
import legacyconnector.vb1_7_3.net.minecraft.screen.slot.Slot;

/** Beta 1.7.3 {@code ContainerDispenser}: the nine slots, then the player's inventory and hotbar. */
public class DispenserScreenHandler extends ScreenHandler {
    private DispenserBlockEntity dispenserBlockEntity;

    public DispenserScreenHandler(Inventory playerInventory, DispenserBlockEntity dispenser) {
        this(playerInventory, dispenser, dispenser);
    }

    /** For a view of a modern dispenser menu: {@code contents} are the menu's nine slots. */
    protected DispenserScreenHandler(Inventory playerInventory, DispenserBlockEntity dispenser, Inventory contents) {
        this.dispenserBlockEntity = dispenser;
        for (int row = 0; row < 3; row++) for (int col = 0; col < 3; col++) addSlot(new Slot(contents, col + row * 3, 62 + col * 18, 17 + row * 18));
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return dispenserBlockEntity.canPlayerUse(player);
    }
}
