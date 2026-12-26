package legacyconnector.v1_12_2.net.minecraft.client.resources;

import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreenResourcePacks;

/** The game's own resources, always last in the list of chosen packs. */
public class ResourcePackListEntryDefault extends ResourcePackListEntryServer {
    public ResourcePackListEntryDefault(GuiScreenResourcePacks gui) {
        super(gui, Minecraft.getMinecraft().getResourcePackRepository().rprDefaultResourcePack);
    }

    @Override
    protected String getResourcePackName() {
        return "Default";
    }

    @Override
    public boolean isServerPack() {
        return false;
    }
}
