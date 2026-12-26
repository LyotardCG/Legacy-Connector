package legacyconnector.v1_7_10.codechicken.lib.render;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import javax.imageio.ImageIO;
import legacyconnector.v1_7_10.codechicken.lib.colour.Colour;
import legacyconnector.v1_7_10.codechicken.lib.colour.ColourARGB;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureManager;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.net.minecraftforge.client.event.TextureStitchEvent;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;

/** CodeChickenLib's texture helpers. */
public class TextureUtils {
    /** Binds the block (0) or item (1) texture atlas. */
    public static void bindAtlas(int atlasIndex) {
        Minecraft.getMinecraft().renderEngine.bindTexture(atlasIndex == 0 ? TextureMap.locationBlocksTexture : TextureMap.locationItemsTexture);
    }

    public static void changeTexture(ResourceLocation texture) {
        Minecraft.getMinecraft().renderEngine.bindTexture(texture);
    }

    public static void changeTexture(String texture) {
        changeTexture(new ResourceLocation(texture));
    }

    /** A sprite of the block atlas by name (the sprite the layer registered for it), or null. */
    public static IIcon getBlockTexture(String name) {
        return Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(name);
    }

    /** Something that registers its icons itself each time the atlas is made. */
    public interface IIconSelfRegister {
        void registerIcons(IIconRegister register);

        /** The atlas: 0 blocks, 1 items. */
        int atlasIndex();
    }

    private static final java.util.List<IIconSelfRegister> REGISTRARS = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static boolean listening;

    public static synchronized void addIconRegistrar(IIconSelfRegister registrar) {
        REGISTRARS.add(registrar);
        if (!listening) MinecraftForge.EVENT_BUS.register(new TextureUtils());
        listening = true;
    }

    @SubscribeEvent
    public void textureLoad(TextureStitchEvent.Pre event) {
        for (IIconSelfRegister r : REGISTRARS) if (r.atlasIndex() == event.map.getTextureType()) r.registerIcons(event.map);
    }

    public static TextureManager engine() {
        return Minecraft.getMinecraft().renderEngine;
    }

    public static InputStream getTextureResource(ResourceLocation texture) throws IOException {
        return Minecraft.getMinecraft().getResourceManager().getResource(texture).getInputStream();
    }

    /** The picture, or null when it cannot be read. */
    public static BufferedImage loadBufferedImage(ResourceLocation texture) {
        try {
            return loadBufferedImage(getTextureResource(texture));
        } catch (IOException | RuntimeException e) {
            org.apache.logging.log4j.LogManager.getLogger("CodeChickenLib").error("Failed to load texture file: {}", texture, e);
            return null;
        }
    }

    public static BufferedImage loadBufferedImage(InputStream in) throws IOException {
        try (in) {
            return ImageIO.read(in);
        }
    }

    public static TextureDataHolder loadTexture(ResourceLocation texture) {
        BufferedImage img = loadBufferedImage(texture);
        if (img == null) throw new RuntimeException("Texture not found: " + texture);
        return new TextureDataHolder(img);
    }

    public static int[] loadTextureData(ResourceLocation texture) {
        return loadTexture(texture).data;
    }

    public static Colour[] loadTextureColours(ResourceLocation texture) {
        return Arrays.stream(loadTextureData(texture)).mapToObj(ColourARGB::new).toArray(Colour[]::new);
    }

    public static void copySubImg(int[] from, int fromWidth, int fromX, int fromY, int width, int height, int[] to, int toWidth, int toX, int toY) {
        for (int y = 0; y < height; y++) System.arraycopy(from, (fromY + y) * fromWidth + fromX, to, (toY + y) * toWidth + toX, width);
    }

    /** A transparent icon of this size. */
    public static IIcon getBlankIcon(int size, IIconRegister register) {
        TextureMap map = (TextureMap) register;
        String name = "blank_" + size;
        if (map.getTextureExtry(name) == null) map.setTextureEntry(name, new TextureSpecial(name).blank(size));
        return register.registerIcon(name);
    }

    /** A new icon under this name whose pixels the caller adds. */
    public static TextureSpecial getTextureSpecial(IIconRegister register, String name) {
        TextureMap map = (TextureMap) register;
        if (map.getTextureExtry(name) != null) throw new IllegalStateException("Texture: " + name + " is already registered");
        TextureSpecial icon = new TextureSpecial(name);
        map.setTextureEntry(name, icon);
        return icon;
    }

    private static IIcon missing(ResourceLocation atlas) {
        return (engine().getTexture(atlas) instanceof TextureMap map ? map : Minecraft.getMinecraft().getTextureMapBlocks()).getAtlasSprite("missingno");
    }

    /** The icon, or the missing texture's for null. */
    public static IIcon safeIcon(IIcon icon) {
        return icon != null ? icon : missing(TextureMap.locationBlocksTexture);
    }

    /** Whether the icon is null or shows the missing texture. */
    public static boolean isMissing(IIcon icon, ResourceLocation atlas) {
        if (icon == null) return true;
        IIcon missing = missing(atlas);
        return icon.getMinU() == missing.getMinU() && icon.getMinV() == missing.getMinV();
    }
}
