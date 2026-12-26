package org.kylebeep.legacyconnector.v1_12_2.client;

import com.mojang.blaze3d.platform.NativeImage;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.FaviconTexture;
import org.slf4j.LoggerFactory;

/** The icon of a row in a mod's own server list: the server's picture of 64 by 64 pixels, or the game's question mark while there is none. */
public final class ServerIcon1122 {
    private static final ResourceLocation UNKNOWN = new ResourceLocation("textures/misc/unknown_server.png");
    private final String address;
    private FaviconTexture picture;

    public ServerIcon1122(String address) {
        this.address = address == null ? "" : address;
    }

    /** Takes the server's picture (base64 of a PNG); false, and the picture there was stays, when it is none. */
    public boolean show(String base64, String name, String ip) {
        try {
            NativeImage image = NativeImage.read(java.util.Base64.getMimeDecoder().decode(base64));
            if (picture == null) picture = FaviconTexture.forServer(Minecraft.getInstance().getTextureManager(), address);
            picture.upload(image);
            return true;
        } catch (java.io.IOException | RuntimeException e) {
            LoggerFactory.getLogger("LegacyConnector/ServerList").error("Invalid icon for server {} ({})", name, ip, e);
            return false;
        }
    }

    public ResourceLocation texture() {
        if (picture == null) return UNKNOWN;
        var at = picture.textureLocation();
        return new ResourceLocation(at.getNamespace(), at.getPath());
    }
}
