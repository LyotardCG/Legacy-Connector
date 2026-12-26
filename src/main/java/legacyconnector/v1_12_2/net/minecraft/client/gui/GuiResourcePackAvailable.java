package legacyconnector.v1_12_2.net.minecraft.client.gui;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import legacyconnector.v1_12_2.net.minecraft.client.resources.ResourcePackListEntry;

/** The packs not in use. */
public class GuiResourcePackAvailable extends GuiResourcePackList {
    public GuiResourcePackAvailable(Minecraft mcIn, int widthIn, int heightIn, List<ResourcePackListEntry> entries) {
        super(mcIn, widthIn, heightIn, entries);
    }

    @Override
    protected String getListHeader() {
        return I18n.format("resourcePack.available.title");
    }
}
