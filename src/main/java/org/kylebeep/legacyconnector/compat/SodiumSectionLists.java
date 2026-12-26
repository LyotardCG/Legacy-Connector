package org.kylebeep.legacyconnector.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.core.SectionPos;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3dc;

/**
 * PACK COMPAT (Sodium 0.8, read in 0.8.13; mod id "sodium"): section lists of a 1.20.1 mod's own. Such a mod collects sections that are not in the
 * camera's graph with Sodium 0.5's {@code VisibleChunkCollector} ({@link VisibleChunkCollector05}) and draws them with a camera of its own.
 *
 * <p>Sodium 0.5 chose the visible faces of a region's sections in every draw, from the camera handed to it. 0.8 keeps a region's draw batches until
 * {@code ChunkRenderList.prepareForRender} is told of another camera section or other sections. {@link #render} therefore prepares the lists for the
 * camera of the call before it draws them. Sodium is reached reflectively (Legacy Connector does not depend on it); a build without these members
 * fails with the missing one named.
 */
public final class SodiumSectionLists {
    private SodiumSectionLists() {}

    private static final String CLIENT = "net.caffeinemc.mods.sodium.client.";

    /** Whether a collector of a mod met a section with an update that waits for its running build; read by the end of the graph update. */
    private static boolean revisit;

    /** Sodium's members, resolved at the first use. */
    private static final class Members {
        static final MethodHandle INSTANCE, MANAGER, COLLECTOR, LAST_COLLECTOR, REBUILD_QUEUE, SORT_QUEUE, NEW_COLLECTOR, VISIT, VISIT_WITH_FLAGS, LISTS, TASKS,
                REVISIT, NEW_LISTS, MARK_DIRTY, OWN_LISTS, CAMERA, SORT_BEHAVIOR, ITERATE, PREPARE, RENDER, CAMERA_X, CAMERA_Y, CAMERA_Z, MODEL_VIEW;
        static final Object ZERO_FRAME_DEFER, SORT_OFF;

        static {
            try {
                MethodHandles.Lookup l = MethodHandles.lookup();
                Class<?> renderer = type("render.SodiumWorldRenderer"), manager = type("render.chunk.RenderSectionManager");
                Class<?> collector = type("render.chunk.lists.SectionCollector"), queue = type("render.chunk.TaskQueueType");
                Class<?> section = type("render.chunk.RenderSection"), camera = type("render.viewport.CameraTransform");
                Class<?> list = type("render.chunk.lists.ChunkRenderList"), sortItems = type("render.chunk.lists.SortItemsProvider");
                INSTANCE = method(l, renderer, "instanceNullable");
                MANAGER = getter(l, renderer, "renderSectionManager");
                COLLECTOR = getter(l, manager, "sectionCollector");
                LAST_COLLECTOR = getter(l, manager, "lastSectionCollector");
                REBUILD_QUEUE = getter(l, collector, "importantRebuildQueueType");
                SORT_QUEUE = getter(l, collector, "importantSortQueueType");
                Constructor<?> made = type("render.chunk.lists.OcclusionSectionCollector").getDeclaredConstructor(int.class, queue, queue);
                made.setAccessible(true);
                NEW_COLLECTOR = l.unreflectConstructor(made).asType(java.lang.invoke.MethodType.methodType(Object.class, int.class, Object.class, Object.class));
                VISIT = method(l, collector, "visit", section);
                VISIT_WITH_FLAGS = method(l, collector, "visitWithFlags", section, int.class);
                LISTS = method(l, collector, "getUnsortedRenderLists");
                TASKS = method(l, collector, "getTaskLists");
                REVISIT = method(l, collector, "needsRevisitForPendingUpdates");
                Constructor<?> lists = type("render.chunk.lists.SortedRenderLists").getDeclaredConstructor(it.unimi.dsi.fastutil.objects.ObjectArrayList.class);
                lists.setAccessible(true);
                NEW_LISTS = l.unreflectConstructor(lists).asType(java.lang.invoke.MethodType.genericMethodType(1));
                MARK_DIRTY = method(l, manager, "markGraphDirty");
                OWN_LISTS = getter(l, manager, "renderLists");
                CAMERA = getter(l, manager, "cameraPosition");
                SORT_BEHAVIOR = getter(l, manager, "sortBehavior");
                ITERATE = method(l, type("render.chunk.lists.ChunkRenderListIterable"), "iterator", boolean.class);
                PREPARE = method(l, list, "prepareForRender", SectionPos.class, sortItems);
                RENDER = method(l, type("render.chunk.ChunkRenderer"), "render", type("render.chunk.ChunkRenderMatrices"), type("gl.device.CommandList"),
                        type("render.chunk.lists.ChunkRenderListIterable"), type("render.chunk.terrain.TerrainRenderPass"), camera, boolean.class);
                CAMERA_X = getter(l, camera, "x");
                CAMERA_Y = getter(l, camera, "y");
                CAMERA_Z = getter(l, camera, "z");
                MODEL_VIEW = method(l, type("render.chunk.ChunkRenderMatrices"), "modelView");
                ZERO_FRAME_DEFER = queue.getField("ZERO_FRAME_DEFER").get(null);
                SORT_OFF = type("render.chunk.translucent_sorting.SortBehavior").getField("OFF").get(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("This build of Sodium has no section lists of the known shape (0.8)", e);
            }
        }

        private static Class<?> type(String name) throws ClassNotFoundException {
            return Class.forName(CLIENT + name, true, SodiumSectionLists.class.getClassLoader());
        }

        private static MethodHandle method(MethodHandles.Lookup l, Class<?> owner, String name, Class<?>... args) throws ReflectiveOperationException {
            Method m = owner.getDeclaredMethod(name, args);
            m.setAccessible(true);
            MethodHandle h = l.unreflect(m);
            for (int p = 0; p < h.type().parameterCount(); p++) {
                if (!h.type().parameterType(p).isPrimitive()) h = h.asType(h.type().changeParameterType(p, Object.class));
            }
            return h.type().returnType().isPrimitive() ? h : h.asType(h.type().changeReturnType(Object.class));
        }

        private static MethodHandle getter(MethodHandles.Lookup l, Class<?> owner, String name) throws ReflectiveOperationException {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            MethodHandle h = l.unreflectGetter(f);
            h = h.asType(h.type().changeParameterType(0, Object.class));
            return f.getType().isPrimitive() ? h : h.asType(h.type().changeReturnType(Object.class));
        }
    }

    private static Object manager() throws Throwable {
        Object renderer = (Object) Members.INSTANCE.invokeExact();
        return renderer == null ? null : (Object) Members.MANAGER.invokeExact(renderer);
    }

    /**
     * A collector of this frame. Its important updates go to the queues of the collector the camera's own search made in this graph update (the user's
     * "defer chunk updates" setting); without one they are built in the frame, as 0.5 did.
     */
    static Object collector(int frame) {
        try {
            Object manager = manager(), own = manager == null ? null : (Object) Members.COLLECTOR.invokeExact(manager);
            if (own == null && manager != null) own = (Object) Members.LAST_COLLECTOR.invokeExact(manager);
            Object rebuild = own == null ? Members.ZERO_FRAME_DEFER : (Object) Members.REBUILD_QUEUE.invokeExact(own);
            Object sort = own == null ? Members.ZERO_FRAME_DEFER : (Object) Members.SORT_QUEUE.invokeExact(own);
            return (Object) Members.NEW_COLLECTOR.invokeExact(frame, rebuild, sort);
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    /** 0.5: every visited section's update is queued, a visible one with something to draw is listed too (0.8 lists a section with any flag). */
    static void visit(Object collector, Object section, boolean visible) {
        try {
            if (visible) Members.VISIT.invokeExact(collector, section);
            else Members.VISIT_WITH_FLAGS.invokeExact(collector, section, 0);
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    /** The lists in the order the regions were visited, as 0.5 made them; {@link #render} prepares them. */
    static Object lists(Object collector) {
        try {
            return (Object) Members.NEW_LISTS.invokeExact((Object) Members.LISTS.invokeExact(collector));
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    static Map<?, ?> tasks(Object collector) {
        try {
            revisit |= (boolean) Members.REVISIT.invokeExact(collector);
            return (Map<?, ?>) (Object) Members.TASKS.invokeExact(collector);
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    /**
     * The end of {@code RenderSectionManager.update}: 0.8 keeps the update of a section that is being built and looks again in the next frame when its own
     * collector met one; a mod's collector is asked the same.
     */
    public static void afterUpdate(Object manager) {
        if (!revisit) return;
        revisit = false;
        try {
            Members.MARK_DIRTY.invokeExact(manager);
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    /**
     * 0.5's {@code ChunkRenderer.render(matrices, commands, lists, pass, camera)}: 0.8 also takes whether translucent quads are sorted by index, which is the
     * manager's setting. The camera's own lists drawn by another camera are prepared for the frame's camera again.
     */
    public static void render(Object renderer, Object matrices, Object commands, Object lists, Object pass, Object camera) {
        try {
            Object manager = manager();
            prepare(lists, SectionPos.of(section((double) Members.CAMERA_X.invokeExact(camera)), section((double) Members.CAMERA_Y.invokeExact(camera)),
                    section((double) Members.CAMERA_Z.invokeExact(camera))));
            boolean sorted = manager != null && (Object) Members.SORT_BEHAVIOR.invokeExact(manager) != Members.SORT_OFF;
            Members.RENDER.invokeExact(renderer, matrices, commands, lists, pass, camera, sorted);
            if (manager != null && (Object) Members.OWN_LISTS.invokeExact(manager) == lists && (Object) Members.CAMERA.invokeExact(manager) instanceof Vector3dc own) {
                prepare(lists, SectionPos.of(section(own.x()), section(own.y()), section(own.z())));
            }
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    private static int section(double at) {
        return SectionPos.posToSectionCoord(at);
    }

    /** The store of the numbers a list is sorted with; it belongs to no frame. */
    private static Object sortItems;

    private static void prepare(Object lists, SectionPos camera) throws Throwable {
        if (sortItems == null) sortItems = (Object) Members.NEW_COLLECTOR.invokeExact(0, Members.ZERO_FRAME_DEFER, Members.ZERO_FRAME_DEFER);
        for (Iterator<?> i = (Iterator<?>) (Object) Members.ITERATE.invokeExact(lists, false); i.hasNext(); ) {
            Members.PREPARE.invokeExact((Object) i.next(), (Object) camera, sortItems);
        }
    }

    /** 0.5's {@code SodiumWorldRenderer.drawChunkLayer} took the camera's pose, 0.8 takes the matrices made from it: a pose with that matrix. */
    public static PoseStack pose(Object matrices) {
        try {
            PoseStack pose = new PoseStack();
            pose.mulPose(new Matrix4f((Matrix4fc) (Object) Members.MODEL_VIEW.invokeExact(matrices)));
            return pose;
        } catch (Throwable t) {
            throw failure(t);
        }
    }

    private static RuntimeException failure(Throwable t) {
        if (t instanceof RuntimeException r) return r;
        if (t instanceof Error e) throw e;
        return new IllegalStateException("Sodium section list call failed", t);
    }
}
