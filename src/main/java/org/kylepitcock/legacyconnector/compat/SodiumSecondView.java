package org.kylepitcock.legacyconnector.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.culling.Frustum;

/**
 * PACK COMPAT (Sodium 0.8, checked against 0.8.15; mod id "sodium"; not legacy code): a second world view
 * ({@link org.kylepitcock.legacyconnector.client.SecondWorldView#renderWorld}) under Sodium. Sodium draws terrain and block entities from its own
 * render lists ({@code RenderSectionManager.renderLists}), which it builds in {@code LevelRenderer.setupRender}; the second view skips that call
 * so the main view's state stays put, and Sodium would draw the main camera's sections from the second camera. {@link #begin} builds Sodium's
 * lists for the second camera (its own section search over the second view's frustum, {@code update} + {@code finalizeRenderLists}) and submits
 * the rebuilds that view needs ({@code updateChunks}); the returned action marks Sodium's graph dirty, so the next main frame searches again
 * from the main camera and replaces this view's lists (putting the old fields back left the main view blank in a client run with the
 * performance mods). Sodium is reached reflectively (Legacy Connector does not depend on it). Without Sodium, or when its members are not where
 * 0.8 has them, {@link #begin} returns null and nothing changes.
 */
public final class SodiumSecondView {
    private static final String RENDERER = "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer";
    private static final String MANAGER = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager";
    private static final String VIEWPORT = "net.caffeinemc.mods.sodium.client.render.viewport.Viewport";

    private static volatile boolean resolved;
    private static Method instanceNullable, createViewport, update, finalizeLists, updateChunks, markGraphDirty;
    private static Field manager;
    private static boolean failureLogged;

    private SodiumSecondView() {}

    /**
     * Sodium's render lists for {@code camera} seen through {@code frustum}, for the frame drawn next. Returns the action that restores the
     * main view's lists, or null when Sodium is not installed or could not be prepared (then the frame draws Sodium's main lists).
     */
    public static Runnable begin(Camera camera, Frustum frustum) {
        if (!resolved) resolve();
        if (instanceNullable == null || camera == null || frustum == null) return null;
        try {
            Object renderer = instanceNullable.invoke(null);
            if (renderer == null) return null;
            Object rsm = manager.get(renderer);
            if (rsm == null) return null;
            Method viewportOf = createViewport != null ? createViewport : frustum.getClass().getMethod("sodium$createViewport");
            Object viewport = viewportOf.invoke(frustum);
            // after the view: the main view's next frame searches the graph again from its own camera (setupTerrain updates while the graph is
            // dirty), so none of this view's lists, collectors or visit stamps outlive it
            Runnable restore = () -> {
                try {
                    markGraphDirty.invoke(rsm);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    logOnce(e);
                }
            };
            try {
                markGraphDirty.invoke(rsm);
                update.invoke(rsm, camera, viewport, false);
                updateChunks.invoke(rsm, false);
                finalizeLists.invoke(rsm, viewport);
            } catch (ReflectiveOperationException | RuntimeException e) {
                restore.run();
                throw e;
            }
            return restore;
        } catch (ReflectiveOperationException | RuntimeException e) {
            logOnce(e);
            return null;
        }
    }

    private static synchronized void resolve() {
        if (resolved) return;
        try {
            if (!net.minecraftforge.fml.ModList.get().isLoaded("sodium")) return;
            ClassLoader loader = Thread.currentThread().getContextClassLoader();
            Class<?> renderer = Class.forName(RENDERER, false, loader);
            Class<?> rsm = Class.forName(MANAGER, false, loader);
            Class<?> viewport = Class.forName(VIEWPORT, false, loader);
            Method inst = renderer.getMethod("instanceNullable");
            Field mgr = renderer.getDeclaredField("renderSectionManager");
            mgr.setAccessible(true);
            Method upd = rsm.getMethod("update", Camera.class, viewport, boolean.class);
            Method fin = rsm.getMethod("finalizeRenderLists", viewport);
            Method chunks = rsm.getMethod("updateChunks", boolean.class);
            Method dirty = rsm.getMethod("markGraphDirty");
            try {
                createViewport = Frustum.class.getMethod("sodium$createViewport");
            } catch (NoSuchMethodException e) {
                createViewport = null; // looked up on the frustum's class at the call
            }
            manager = mgr;
            update = upd;
            finalizeLists = fin;
            updateChunks = chunks;
            markGraphDirty = dirty;
            instanceNullable = inst;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            instanceNullable = null;
            logOnce(e);
        } finally {
            resolved = true;
        }
    }

    private static void logOnce(Throwable e) {
        if (failureLogged) return;
        failureLogged = true;
        org.slf4j.LoggerFactory.getLogger("LegacyConnector/SecondView").warn(
                "Sodium's render lists could not be built for a legacy second world view; it draws the main view's sections", e);
    }
}
