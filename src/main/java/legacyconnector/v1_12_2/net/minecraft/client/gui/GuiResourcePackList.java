package legacyconnector.v1_12_2.net.minecraft.client.gui;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_12_2.net.minecraft.client.resources.ResourcePackListEntry;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;

/** One of the two lists of the resource packs screen, under its heading. It shows the list it was given, live. */
public abstract class GuiResourcePackList extends GuiListExtended {
    protected final Minecraft mc;
    protected final List<ResourcePackListEntry> resourcePackEntries;

    public GuiResourcePackList(Minecraft mcIn, int widthIn, int heightIn, List<ResourcePackListEntry> entries) {
        super(mcIn, widthIn, heightIn, 32, heightIn - 51, 36);
        this.mc = mcIn;
        this.resourcePackEntries = entries;
        this.centerListVertically = false;
        setHasListHeader(true, (int) (mcIn.fontRenderer.FONT_HEIGHT * 1.5F));
    }

    @Override
    protected void drawListHeader(int insideLeft, int insideTop, Tessellator tessellatorIn) {
        String heading = TextFormatting.UNDERLINE + "" + TextFormatting.BOLD + getListHeader();
        mc.fontRenderer.drawString(heading, insideLeft + width / 2 - mc.fontRenderer.getStringWidth(heading) / 2, Math.min(top + 3, insideTop), 0xFFFFFF);
    }

    protected abstract String getListHeader();

    public List<ResourcePackListEntry> getList() {
        return resourcePackEntries;
    }

    @Override
    protected int getSize() {
        return getList().size();
    }

    @Override
    public ResourcePackListEntry getListEntry(int index) {
        return getList().get(index);
    }

    @Override
    public int getListWidth() {
        return width;
    }

    @Override
    protected int getScrollBarX() {
        return right - 6;
    }
}
