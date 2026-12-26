package legacyconnector.v1_7_10.codechicken.lib.colour;

import java.awt.image.BufferedImage;
import legacyconnector.v1_7_10.codechicken.lib.render.TextureUtils;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/** Colours read from the first row of a picture, picked by a position from 0 to 1. */
public class CustomGradient {
    /** 0xRRGGBBAA each. */
    public int[] gradient;

    public CustomGradient(ResourceLocation textureFile) {
        BufferedImage img = TextureUtils.loadBufferedImage(textureFile);
        if (img == null) throw new RuntimeException("File not found: " + textureFile);
        gradient = new int[img.getWidth()];
        for (int x = 0; x < gradient.length; x++) gradient[x] = Integer.rotateLeft(img.getRGB(x, 0), 8);
    }

    public ColourRGBA getColour(double position) {
        return new ColourRGBA(getColourI(position));
    }

    public int getColourI(double position) {
        return gradient[Math.max(0, Math.min(gradient.length - 1, (int) (gradient.length * position)))];
    }
}
