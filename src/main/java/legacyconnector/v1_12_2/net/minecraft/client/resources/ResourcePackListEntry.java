package legacyconnector.v1_12_2.net.minecraft.client.resources;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.gui.Gui;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiListExtended;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreenResourcePacks;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiYesNo;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.settings.GameSettings;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/**
 * A pack in the resource packs screen's lists: its icon, name and description, and over the icon under the mouse the arrows that move it
 * to the other list, up and down. The icon's own click does what the arrow shows.
 */
public abstract class ResourcePackListEntry implements GuiListExtended.IGuiListEntry {
    private static final ResourceLocation RESOURCE_PACKS_TEXTURE = new ResourceLocation("textures/gui/resource_packs.png");
    /** The pack format 1.12.2 took without a warning ({@code Entry.getPackFormat} answers it for every pack that fits this game). */
    private static final int FORMAT = 3;
    private static final int ICON = 32;
    private static final int TEXT_WIDTH = 157;

    protected final Minecraft mc;
    protected final GuiScreenResourcePacks resourcePacksGUI;

    public ResourcePackListEntry(GuiScreenResourcePacks gui) {
        this.resourcePacksGUI = gui;
        this.mc = Minecraft.getMinecraft();
    }

    /** Abstract in 1.12.2; an entry made for an older version, which did not have it, fits. */
    protected int getResourcePackFormat() {
        return FORMAT;
    }

    protected abstract String getResourcePackName();

    protected abstract String getResourcePackDescription();

    protected abstract void bindResourcePackIcon();

    /** Whether this is the server's pack (never: the game handles server packs). */
    public boolean isServerPack() {
        return false;
    }

    /** Whether the entry can be moved at all (the default and the server's pack cannot). */
    protected boolean showHoverOverlay() {
        return true;
    }

    protected boolean canMoveRight() {
        return !resourcePacksGUI.hasResourcePackEntry(this);
    }

    protected boolean canMoveLeft() {
        return resourcePacksGUI.hasResourcePackEntry(this);
    }

    private boolean movesPast(int step) {
        List<ResourcePackListEntry> list = resourcePacksGUI.getListContaining(this);
        int at = list.indexOf(this);
        int to = at + step;
        return at >= 0 && to >= 0 && to < list.size() && list.get(to).showHoverOverlay();
    }

    protected boolean canMoveUp() {
        return movesPast(-1);
    }

    protected boolean canMoveDown() {
        return movesPast(1);
    }

    @Override
    public void drawEntry(int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY, boolean isSelected, float partialTicks) {
        var font = mc.fontRenderer;
        if (font == null) return;
        int format = getResourcePackFormat();
        if (format != FORMAT) {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            Gui.drawRect(x - 1, y - 1, x + listWidth - 9, y + slotHeight + 1, 0xFF770000);
        }
        bindResourcePackIcon();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, ICON, ICON, 32.0F, 32.0F);
        String name = getResourcePackName();
        String description = getResourcePackDescription();
        if (showHoverOverlay() && (isSelected || GameSettings.mcc$get$touchscreen(Minecraft.mcc$get$gameSettings(mc)))) {
            Gui.drawRect(x, y, x + ICON, y + ICON, 0xA0909090);
            mc.getTextureManager().bindTexture(RESOURCE_PACKS_TEXTURE);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            if (format != FORMAT) {
                name = I18n.format("resourcePack.incompatible");
                description = I18n.format("resourcePack.incompatible." + (format < FORMAT ? "old" : "new"));
            }
            drawArrows(x, y, mouseX - x, mouseY - y);
        }
        if (font.getStringWidth(name) > TEXT_WIDTH) name = font.trimStringToWidth(name, TEXT_WIDTH - font.getStringWidth("...")) + "...";
        font.drawStringWithShadow(name, x + ICON + 2, y + 1, 0xFFFFFF);
        if (description == null) return;
        List<String> lines = font.listFormattedStringToWidth(description, TEXT_WIDTH);
        for (int i = 0; i < Math.min(2, lines.size()); i++) font.drawStringWithShadow(lines.get(i), x + ICON + 2, y + 12 + 10 * i, 0x808080);
    }

    private void drawArrows(int x, int y, int overX, int overY) {
        if (canMoveRight()) {
            drawArrow(x, y, 0, overX < ICON);
            return;
        }
        boolean rightHalf = overX > 16 && overX < ICON;
        if (canMoveLeft()) drawArrow(x, y, 32, overX < 16);
        if (canMoveUp()) drawArrow(x, y, 96, rightHalf && overY < 16);
        if (canMoveDown()) drawArrow(x, y, 64, rightHalf && overY > 16);
    }

    private static void drawArrow(int x, int y, int u, boolean lit) {
        Gui.drawModalRectWithCustomSizedTexture(x, y, u, lit ? 32.0F : 0.0F, ICON, ICON, 256.0F, 256.0F);
    }

    @Override
    public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX, int relativeY) {
        if (!showHoverOverlay() || relativeX > ICON) return false;
        if (canMoveRight()) {
            choose();
            return true;
        }
        if (relativeX < 16 && canMoveLeft()) {
            resourcePacksGUI.getListContaining(this).remove(this);
            resourcePacksGUI.getAvailableResourcePacks().add(0, this);
            resourcePacksGUI.markChanged();
            return true;
        }
        if (relativeX > 16 && relativeY < 16 && canMoveUp()) return shift(-1);
        if (relativeX > 16 && relativeY > 16 && canMoveDown()) return shift(1);
        return false;
    }

    private boolean shift(int step) {
        List<ResourcePackListEntry> list = resourcePacksGUI.getListContaining(this);
        int at = list.indexOf(this);
        list.remove(this);
        list.add(at + step, this);
        resourcePacksGUI.markChanged();
        return true;
    }

    /** To the top of the chosen packs, below a server's; a pack for another version only after a question. */
    private void choose() {
        resourcePacksGUI.markChanged();
        List<ResourcePackListEntry> chosen = resourcePacksGUI.getSelectedResourcePacks();
        int top = !chosen.isEmpty() && chosen.get(0).isServerPack() ? 1 : 0;
        int format = getResourcePackFormat();
        if (format == FORMAT) {
            moveToChosen(top);
            return;
        }
        mc.displayGuiScreen(new GuiYesNo((yes, id) -> {
            mc.displayGuiScreen(resourcePacksGUI);
            if (yes) moveToChosen(top);
        }, I18n.format("resourcePack.incompatible.confirm.title"), I18n.format("resourcePack.incompatible.confirm." + (format > FORMAT ? "new" : "old")), 0));
    }

    private void moveToChosen(int index) {
        resourcePacksGUI.getListContaining(this).remove(this);
        resourcePacksGUI.getSelectedResourcePacks().add(index, this);
    }

    @Override
    public void updatePosition(int slotIndex, int x, int y, float partialTicks) {
    }

    @Override
    public void mouseReleased(int slotIndex, int x, int y, int mouseEvent, int relativeX, int relativeY) {
    }
}
