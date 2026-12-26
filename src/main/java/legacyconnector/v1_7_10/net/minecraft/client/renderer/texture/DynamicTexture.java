package legacyconnector.v1_7_10.net.minecraft.client.renderer.texture;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import legacyconnector.v1_7_10.net.minecraft.client.resources.IResourceManager;

/**
 * A texture drawn by the mod into an ARGB array ({@link #getTextureData()}), uploaded by {@link #updateDynamicTexture()}.
 * As in 1.7.10 it is an {@link AbstractTexture} that has its texture id from its constructor on (mods read the inherited field to see
 * whether a texture is there); made while mods load, off the render thread, the id is 0 until the texture is first used there.
 * Registered under a location through {@link TextureManager#loadTexture}, it becomes a modern dynamic texture.
 */
public class DynamicTexture extends AbstractTexture {
    private final int width;
    private final int height;
    private final int[] dynamicTextureData;
    private net.minecraft.client.renderer.texture.DynamicTexture modern;

    public DynamicTexture(int width, int height) {
        this.width = width;
        this.height = height;
        this.dynamicTextureData = new int[width * height];
        this.glTextureId = getGlTextureId();
    }

    public DynamicTexture(java.awt.image.BufferedImage image) {
        this(image.getWidth(), image.getHeight());
        image.getRGB(0, 0, width, height, dynamicTextureData, 0, width);
        updateDynamicTexture();
    }

    public int[] getTextureData() {
        return dynamicTextureData;
    }

    /** The modern texture, created on first use (needs the render thread). */
    public synchronized net.minecraft.client.renderer.texture.DynamicTexture mcc$modern() {
        if (modern == null) modern = new Modern(new NativeImage(width, height, true));
        return modern;
    }

    /**
     * Frees the texture's GL object (it is created again by the next use). Always through the render queue: whatever was queued for the texture before
     * still finds it.
     */
    @Override
    public synchronized void deleteGlTexture() {
        glTextureId = -1;
        if (modern == null) return;
        var old = modern;
        modern = null;
        com.mojang.blaze3d.systems.RenderSystem.recordRenderCall(old::close);
    }

    public void updateDynamicTexture() {
        NativeImage image = mcc$modern().getPixels();
        if (image == null) return;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = dynamicTextureData[y * width + x];
                int abgr = argb & 0xFF00FF00 | (argb >> 16 & 255) | (argb & 255) << 16;
                image.setPixelRGBA(x, y, abgr);
            }
        }
        if (com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) {
            mcc$modern().upload();
        } else if (!uploadQueued) {
            // made while mods load (LOTR's connected-texture icons in registerBlockIcons): no GL context on this thread, a native call
            // aborts the JVM (#370). The pixels are in the image already; the upload runs on the render thread, once per batch of updates.
            uploadQueued = true;
            com.mojang.blaze3d.systems.RenderSystem.recordRenderCall(() -> {
                uploadQueued = false;
                var m = modern;
                if (m == null || m.getPixels() == null) return; // deleted meanwhile
                m.upload();
                getGlTextureId();
            });
        }
    }

    private volatile boolean uploadQueued;

    @Override
    public void loadTexture(IResourceManager manager) throws IOException {
    }

    @Override
    public int getGlTextureId() {
        // a GL id needs the render thread (same convention as AbstractTexture); the texture gets its id when first used there
        if (!com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) return 0;
        return glTextureId = mcc$modern().getId();
    }

    /** The modern texture: keeps a linear magnification filter the legacy code set, which the modern renderer's draws reset. */
    public static final class Modern extends org.kylebeep.legacyconnector.core.client.PatientDynamicTexture {
        public volatile boolean mcc$linear;

        Modern(NativeImage image) {
            super(image);
        }

        @Override
        public void setFilter(boolean blur, boolean mipmap) {
            super.setFilter(blur || mcc$linear, mipmap);
        }
    }
}
