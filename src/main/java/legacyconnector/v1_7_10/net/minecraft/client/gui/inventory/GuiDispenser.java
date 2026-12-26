package legacyconnector.v1_7_10.net.minecraft.client.gui.inventory;

import legacyconnector.v1_7_10.net.minecraft.client.resources.I18n;
import legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.ContainerDispenser;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityDispenser;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** 1.7.10's screen of a dispenser or dropper (mods open it for a block of their own, e.g. one that moves with a vehicle, and subclass it). */
public class GuiDispenser extends GuiContainer {
    private static final ResourceLocation dispenserGuiTextures = new ResourceLocation("textures/gui/container/dispenser.png");
    public TileEntityDispenser tileDispenser;

    public GuiDispenser(InventoryPlayer inventory, TileEntityDispenser dispenser) {
        super(new ContainerDispenser(inventory, dispenser));
        this.tileDispenser = dispenser;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String name = tileDispenser.hasCustomInventoryName() ? tileDispenser.getInventoryName() : I18n.format(tileDispenser.getInventoryName());
        fontRendererObj.drawString(name, xSize / 2 - fontRendererObj.getStringWidth(name) / 2, 6, 4210752);
        fontRendererObj.drawString(I18n.format("container.inventory"), 8, ySize - 96 + 2, 4210752);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        RenderContext.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(dispenserGuiTextures);
        int left = (width - xSize) / 2;
        int top = (height - ySize) / 2;
        drawTexturedModalRect(left, top, 0, 0, xSize, ySize);
    }
}
