package org.kylebeep.legacyconnector.core.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.DynamicTexture;

/**
 * A dynamic texture that may be closed before it is set up. The game's own, made off the render thread, sets itself up from the render queue and fails
 * there without its pixels, which ended the game's start: a mod's texture deleted at once, or replaced by another under the same name (the texture
 * manager then closes it directly). Here such a close waits until the set-up is done.
 */
public class PatientDynamicTexture extends DynamicTexture {
    private boolean waiting;
    private boolean closed;

    public PatientDynamicTexture(NativeImage image) {
        super(image);
        if (RenderSystem.isOnRenderThread()) return;
        waiting = true;
        RenderSystem.recordRenderCall(this::ready); // behind the set-up, which the constructor above queued
    }

    /** An empty one, as the game's type. */
    public static DynamicTexture of(int width, int height) {
        return new PatientDynamicTexture(new NativeImage(width, height, true));
    }

    private void ready() {
        synchronized (this) {
            waiting = false;
            if (!closed) return;
        }
        super.close();
    }

    @Override
    public void close() {
        synchronized (this) {
            closed = true;
            if (waiting) return;
        }
        super.close();
    }
}
