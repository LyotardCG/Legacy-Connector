package legacyconnector.v1_7_10.codechicken.lib.render;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/** Pictures that hold a grid of icons, as terrain.png did; each requested one becomes a sprite of the atlas. */
public class SpriteSheetManager {
    private static final Map<String, SpriteSheet> SHEETS = new HashMap<>();

    public static SpriteSheet getSheet(ResourceLocation resource) {
        return getSheet(16, 16, resource);
    }

    public static synchronized SpriteSheet getSheet(int tilesX, int tilesY, ResourceLocation resource) {
        return SHEETS.computeIfAbsent(resource.toString(), k -> new SpriteSheet(tilesX, tilesY, resource));
    }

    public static class SpriteSheet implements TextureUtils.IIconSelfRegister {
        private final int tilesX;
        private final int tilesY;
        private final ResourceLocation resource;
        private final TextureSpecial[] sprites;
        private TextureDataHolder texture;
        public int atlasIndex;

        private SpriteSheet(int tilesX, int tilesY, ResourceLocation resource) {
            this.tilesX = tilesX;
            this.tilesY = tilesY;
            this.resource = resource;
            this.sprites = new TextureSpecial[tilesX * tilesY];
        }

        public void requestIndicies(int... indices) {
            for (int i : indices) setupSprite(i);
        }

        /** The picture is read again each time the atlas is made (another resource pack). */
        @Override
        public void registerIcons(IIconRegister register) {
            TextureMap map = (TextureMap) register;
            texture = null;
            for (TextureSpecial sprite : sprites) if (sprite != null) map.setTextureEntry(sprite.getIconName(), sprite);
        }

        public TextureSpecial setupSprite(int i) {
            if (sprites[i] == null) sprites[i] = new TextureSpecial(resource + "_" + i).baseFromSheet(this, i);
            return sprites[i];
        }

        private TextureDataHolder texture() {
            if (texture == null) texture = TextureUtils.loadTexture(resource);
            return texture;
        }

        public IIcon getSprite(int index) {
            if (sprites[index] == null) {
                throw new IllegalArgumentException("Sprite at index: " + index + " from texture file " + resource + " was not preloaded.");
            }
            return sprites[index];
        }

        /** The pixels of one icon of the sheet. */
        public TextureDataHolder createSprite(int index) {
            int w = spriteWidth(), h = spriteHeight();
            TextureDataHolder sprite = new TextureDataHolder(w, h);
            TextureUtils.copySubImg(texture().data, texture().width, index % tilesX * w, index / tilesX * h, w, h, sprite.data, w, 0, 0);
            return sprite;
        }

        public int spriteWidth() {
            return texture().width / tilesX;
        }

        public int spriteHeight() {
            return texture().height / tilesY;
        }

        public TextureSpecial bindTextureFX(int i, TextureFX textureFX) {
            return setupSprite(i).addTextureFX(textureFX);
        }

        public SpriteSheet selfRegister(int atlas) {
            atlasIndex = atlas;
            TextureUtils.addIconRegistrar(this);
            return this;
        }

        @Override
        public int atlasIndex() {
            return atlasIndex;
        }
    }
}
