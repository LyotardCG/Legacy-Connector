package legacyconnector.v1_7_10.codechicken.lib.render;

/** A picture a mod computes anew each tick. The game's own atlases show the picture of the first tick only; see {@link TextureSpecial#updateAnimation}. */
public class TextureFX {
    /** 0xAARRGGBB each. */
    public int[] imageData;
    public int tileSizeBase = 16;
    public int tileSizeSquare = 256;
    public int tileSizeMask = 15;
    public int tileSizeSquareMask = 255;
    public boolean anaglyphEnabled;
    public TextureSpecial texture;

    public TextureFX(int spriteIndex, SpriteSheetManager.SpriteSheet sheet) {
        texture = sheet.bindTextureFX(spriteIndex, this);
    }

    public TextureFX(int size, String name) {
        texture = new TextureSpecial(name).blank(size).selfRegister().addTextureFX(this);
    }

    public TextureFX setAtlas(int index) {
        texture.atlasIndex = index;
        return this;
    }

    public void setup() {
        imageData = new int[tileSizeSquare];
    }

    public void onTextureDimensionsUpdate(int width, int height) {
        if (width != height) throw new IllegalArgumentException("Non-Square textureFX not supported (" + width + ":" + height + ")");
        tileSizeBase = width;
        tileSizeSquare = width * width;
        tileSizeMask = width - 1;
        tileSizeSquareMask = tileSizeSquare - 1;
        setup();
    }

    public void update() {
        onTick();
    }

    public void onTick() {}

    public boolean changed() {
        return true;
    }
}
