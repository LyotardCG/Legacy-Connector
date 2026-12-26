package legacyconnector.v1_7_10.codechicken.lib.render;

import java.awt.image.BufferedImage;

/** The pixels (0xAARRGGBB) of a picture. */
public class TextureDataHolder {
    public int width;
    public int height;
    public int[] data;

    public TextureDataHolder(int width, int height) {
        this(new int[width * height], width);
    }

    public TextureDataHolder(int[] data, int width) {
        this.data = data;
        this.width = width;
        this.height = data.length / width;
    }

    public TextureDataHolder(BufferedImage img) {
        this(img.getRGB(0, 0, img.getWidth(), img.getHeight(), null, 0, img.getWidth()), img.getWidth());
    }

    /** Gives this holder an array of its own. */
    public TextureDataHolder copyData() {
        data = data.clone();
        return this;
    }
}
