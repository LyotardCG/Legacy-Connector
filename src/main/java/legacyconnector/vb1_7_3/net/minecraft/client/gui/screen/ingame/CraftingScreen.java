package legacyconnector.vb1_7_3.net.minecraft.client.gui.screen.ingame;

import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerInventory;
import legacyconnector.vb1_7_3.net.minecraft.screen.CraftingScreenHandler;
import legacyconnector.vb1_7_3.net.minecraft.world.World;
import org.kylebeep.legacyconnector.vb1_7_3.GuiDrawB173;

/**
 * Beta 1.7.3 {@code GuiCrafting}: the 3x3 grid over the player's inventory, drawn from {@code /gui/crafting.png}. Beta's screen handed the
 * container's {@code onClosed} its player when it went away; the menu that hosts the container does that here, once.
 */
public class CraftingScreen extends HandledScreen {
    public CraftingScreen(PlayerInventory inventory, World world, int x, int y, int z) {
        super(new CraftingScreenHandler(inventory, world, x, y, z));
    }

    @Override
    protected void drawForeground() {
        textRenderer.draw("Crafting", 28, 6, 0x404040);
        textRenderer.draw("Inventory", 8, backgroundHeight - 96 + 2, 0x404040);
    }

    @Override
    protected void drawBackground(float delta) {
        int texture = minecraft.textureManager.getTextureId("/gui/crafting.png");
        GuiDrawB173.color(1.0F, 1.0F, 1.0F, 1.0F);
        GuiDrawB173.bind(texture);
        drawTexture((width - backgroundWidth) / 2, (height - backgroundHeight) / 2, 0, 0, backgroundWidth, backgroundHeight);
    }
}
