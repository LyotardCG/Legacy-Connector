package org.kylebeep.legacyconnector.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import org.kylebeep.legacyconnector.compat.IrisState;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * The depth that RenderWorldLastEvent handlers draw against. 1.7.10 to 1.14.4 drew the translucent block layer with depth writes off
 * ({@code glDepthMask(false)} around the pass), so what a mod drew at the end of the world (particles, beams) showed through translucent blocks. The
 * modern layer writes depth, and a beam inside or behind a mod's translucent barrier was gone. The depth buffer is copied right before that
 * layer and stands in for the real one while legacy handlers draw. The layer itself and everything modern keep their depth. Frames in which no
 * handler draws copy nothing ({@link DepthStandIn}).
 *
 * <p>With "Fabulous!" graphics the layer has a target of its own, but putting the targets together clears the main depth and fills it with that of a
 * screen-wide quad, so that at the end of the world everything a mod draws was hidden by nothing visible; the copy is the depth it needs there too. A
 * shader pack (Iris) draws the world into colour buffers of its own over the main target's depth texture, takes its own copy of it at the same place
 * and puts its picture on the main target before the handlers draw, so there it is the same again. Its hand is drawn with the world and is in the copy
 * (a see-through held item is not). {@code -Dlegacyconnector.worldLastDepth=false} turns all of it off.
 */
public final class WorldLastDepth {
    private WorldLastDepth() {}

    private static final boolean ON = org.kylebeep.legacyconnector.core.flags.Flags.WORLD_LAST_DEPTH.on();
    private static final List<BooleanSupplier> LISTENERS = new CopyOnWriteArrayList<>();
    /** The depth before the translucent layer, and the real one while the former stands in for it. */
    private static RenderTarget before, real;
    private static boolean failed;
    private static final DepthStandIn STAND_IN = new DepthStandIn(new DepthStandIn.Copies() {
        @Override
        public boolean keep() {
            return copyBefore();
        }

        @Override
        public boolean putIn() {
            RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
            if (SecondWorldView.drawingWholeView() || !fits(before, main) || !bound(main)) return false;
            // the copy stays valid until the next frame: 1.7.10 and 1.12.2 mods in one pack each draw their own event
            real = fitting(real, main);
            copy(main, real, main);
            copy(before, main, main);
            return true;
        }

        @Override
        public void putBack() {
            RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
            copy(real, main, main);
        }
    });

    /** A version's event bridge says whether a mod listens to its RenderWorldLastEvent (without one nothing is copied). */
    public static void listens(BooleanSupplier any) {
        LISTENERS.add(any);
    }

    /** Right before the translucent block layer of the main view (and after a shader pack's hand). */
    public static void beforeTranslucent() {
        if (!ON || failed || SecondWorldView.drawingWholeView()) return;
        STAND_IN.frame(RenderSystem.isOnRenderThread() && wanted());
    }

    private static boolean copyBefore() {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        // these two leave another target bound, or none; the world's depth is the main target's all the same
        boolean elsewhere = Minecraft.useShaderTransparency() || Boolean.TRUE.equals(IrisState.shaderPackInUse());
        if (!elsewhere) return bound(main) && copyBefore(main);
        int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING), read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        try {
            return copyBefore(main);
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
        }
    }

    private static boolean copyBefore(RenderTarget main) {
        RenderTarget last = before;
        before = fitting(before, main);
        // asked for a new target only: the answer makes some drivers wait for everything drawn so far
        boolean check = before != last;
        if (check) for (int i = 0; i < 16 && GL11.glGetError() != GL11.GL_NO_ERROR; i++) { /* errors made by others */ }
        copy(main, before, main);
        if (check && GL11.glGetError() != GL11.GL_NO_ERROR) failed = true; // depth formats that do not match (another mod's main target): the real depth stays in use
        return !failed;
    }

    /** Runs legacy handlers against the depth before this frame's translucent layer, when there is one. */
    public static void draw(Runnable handlers) {
        STAND_IN.draw(() -> {
            STAND_IN.drawing(); // these draw without the emulated GL state, so nothing says when one of them begins
            handlers.run();
        }, () -> {});
    }

    /** {@link #draw(Runnable)} for handlers that draw through the emulated GL state: the depth is only exchanged once one of them uses it. */
    public static void draw(Runnable handlers, Runnable finish) {
        STAND_IN.draw(() -> {
            RenderContext.onFirstUse(STAND_IN::drawing);
            try {
                handlers.run();
            } finally {
                RenderContext.onFirstUse(null);
            }
        }, finish);
    }

    private static boolean wanted() {
        for (var any : LISTENERS) if (any.getAsBoolean()) return true;
        return false;
    }

    private static void copy(RenderTarget from, RenderTarget to, RenderTarget main) {
        to.copyDepthFrom(from);
        main.bindWrite(false); // copyDepthFrom leaves no target bound
    }

    private static boolean bound(RenderTarget main) {
        return GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING) == main.frameBufferId;
    }

    private static boolean fits(RenderTarget target, RenderTarget main) {
        return target != null && target.width == main.width && target.height == main.height && target.isStencilEnabled() == main.isStencilEnabled();
    }

    /** A target of the main one's size and depth format. */
    private static RenderTarget fitting(RenderTarget target, RenderTarget main) {
        if (fits(target, main)) return target;
        if (target != null) target.destroyBuffers();
        target = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        if (main.isStencilEnabled()) target.enableStencil();
        main.bindWrite(false);
        return target;
    }
}
