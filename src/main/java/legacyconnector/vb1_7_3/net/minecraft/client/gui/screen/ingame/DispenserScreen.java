package legacyconnector.vb1_7_3.net.minecraft.client.gui.screen.ingame;

import legacyconnector.vb1_7_3.net.minecraft.block.entity.DispenserBlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerInventory;
import legacyconnector.vb1_7_3.net.minecraft.screen.DispenserScreenHandler;
import org.kylebeep.legacyconnector.vb1_7_3.GuiDrawB173;

/** Beta 1.7.3 {@code GuiDispenser}: nine slots over the player's inventory, drawn from {@code /gui/trap.png}. */
public class DispenserScreen extends HandledScreen {
    public DispenserScreen(PlayerInventory inventory, DispenserBlockEntity dispenser) {
        super(new DispenserScreenHandler(inventory, dispenser));
    }

    @Override
    protected void drawForeground() {
        textRenderer.draw("Dispenser", 60, 6, 0x404040);
        textRenderer.draw("Inventory", 8, backgroundHeight - 96 + 2, 0x404040);
    }

    @Override
    protected void drawBackground(float delta) {
        int texture = minecraft.textureManager.getTextureId("/gui/trap.png");
        GuiDrawB173.color(1.0F, 1.0F, 1.0F, 1.0F);
        GuiDrawB173.bind(texture);
        drawTexture((width - backgroundWidth) / 2, (height - backgroundHeight) / 2, 0, 0, backgroundWidth, backgroundHeight);
    }
}
