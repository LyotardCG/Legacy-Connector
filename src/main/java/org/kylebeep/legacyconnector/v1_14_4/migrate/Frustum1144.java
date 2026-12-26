package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import org.joml.Matrix4f;

/**
 * 1.14's {@code Frustum} (MCP {@code ClippingHelperImpl}): the one {@link FrustumData1144} of the game, which 1.14 filled anew at the start of each level
 * render. Mods keep the object of {@link #getFrustum()}, so it takes the view of the level render running now when it is asked.
 */
public class Frustum1144 extends FrustumData1144 {
    private static final Frustum1144 FRUSTUM = new Frustum1144();

    private Object seen;

    public Frustum1144() {}

    public static FrustumData1144 getFrustum() {
        FRUSTUM.refresh();
        return FRUSTUM;
    }

    /** The view of the matrices in force now. */
    public void calculateFrustum() {
        set(RenderSystem.getProjectionMatrix(), RenderSystem.getModelViewMatrix());
    }

    @Override
    void refresh() {
        if (this != FRUSTUM) return;
        Frustum level = Minecraft.getInstance().levelRenderer.getFrustum();
        if (level == null) {
            calculateFrustum();
        } else if (seen != level) {
            set(new Matrix4f(level.matrix), new Matrix4f());
            seen = level;
        }
    }
}
