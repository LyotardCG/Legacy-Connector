package legacyconnector.v1_12_2.net.minecraft.client.resources;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreenResourcePacks;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.DynamicTexture;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureUtil;
import legacyconnector.v1_12_2.net.minecraft.client.resources.data.PackMetadataSection;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;

/** A pack that is always in use and stays where it is in the list: the server's, and the game's own ({@link ResourcePackListEntryDefault}). */
public class ResourcePackListEntryServer extends ResourcePackListEntry {
    private final IResourcePack resourcePack;
    private final ResourceLocation resourcePackIcon;

    public ResourcePackListEntryServer(GuiScreenResourcePacks gui, IResourcePack pack) {
        super(gui);
        this.resourcePack = pack;
        this.resourcePackIcon = mc.getTextureManager().getDynamicTextureLocation("texturepackicon", icon(pack));
    }

    private static DynamicTexture icon(IResourcePack pack) {
        try {
            var image = pack == null ? null : pack.getPackImage();
            if (image != null) return new DynamicTexture(image);
        } catch (IOException e) {
            // no icon
        }
        return TextureUtil.MISSING_TEXTURE;
    }

    @Override
    protected int getResourcePackFormat() {
        return 3;
    }

    @Override
    protected String getResourcePackDescription() {
        try {
            PackMetadataSection about = resourcePack == null ? null
                    : resourcePack.getPackMetadata(mc.getResourcePackRepository().rprMetadataSerializer, "pack");
            if (about != null) return about.getPackDescription().getFormattedText();
        } catch (IOException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Gui").error("Couldn't load metadata info", e);
        }
        return TextFormatting.RED + "Missing pack.mcmeta :(";
    }

    @Override
    protected boolean canMoveRight() {
        return false;
    }

    @Override
    protected boolean canMoveLeft() {
        return false;
    }

    @Override
    protected boolean canMoveUp() {
        return false;
    }

    @Override
    protected boolean canMoveDown() {
        return false;
    }

    @Override
    protected String getResourcePackName() {
        return "Server";
    }

    @Override
    protected void bindResourcePackIcon() {
        mc.getTextureManager().bindTexture(resourcePackIcon);
    }

    @Override
    protected boolean showHoverOverlay() {
        return false;
    }

    @Override
    public boolean isServerPack() {
        return true;
    }
}
