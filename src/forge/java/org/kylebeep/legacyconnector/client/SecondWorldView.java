package org.kylebeep.legacyconnector.client;

import java.util.List;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Forge 1.20.1 version: second views of the world that legacy code draws itself (portals, mirrors, camera monitors).
 * shortcut: nothing is drawn. 1.20.1 keeps {@code LevelRenderer.renderChunkLayer} and the visible section list private and its
 * {@code renderLevel} differs from 1.21's; open them with an access transformer and port upstream's version when a hosted mod needs it
 * (Portal Gun portals, SecurityCraft cameras).
 */
public final class SecondWorldView {
    public static final int SOLID = 0, CUTOUT_MIPPED = 1, CUTOUT = 2, TRANSLUCENT = 3;

    private SecondWorldView() {}

    /** The number of layers drawn: none. */
    public static int drawLayer(int layer, Entity camera, double partialTicks) {
        return 0;
    }

    /** Whether a whole second view is being drawn: never. */
    public static boolean drawingWholeView() {
        return false;
    }

    /** The game's compiled section at the origin: none is given out. */
    public static ChunkRenderDispatcher.CompiledChunk gameCompiledAt(int x, int y, int z) {
        return null;
    }

    /** The sections a legacy renderer chose for a second view itself. */
    public interface ModView {
        boolean collect(Vec3 camera, Frustum frustum, List<ChunkRenderDispatcher.RenderChunk> game, List<DetachedSection> own);
    }

    /** Hears every section the game marks dirty. */
    public interface SectionDirtyListener {
        void sectionDirty(int sectionX, int sectionY, int sectionZ, boolean immediate);
    }

    /** Never told: only second views, which are not drawn, need it. */
    public static void addSectionDirtyListener(SectionDirtyListener listener) {}

    /** False: nothing was drawn. */
    public static boolean renderWorld(Entity camera, float partialTick, com.mojang.blaze3d.pipeline.RenderTarget target) {
        return false;
    }

    public static boolean renderWorld(Entity camera, float partialTick, com.mojang.blaze3d.pipeline.RenderTarget target, ModView modView) {
        return false;
    }

    /** The game's section at the block origin {@code (x, y, z)}: none is given out, legacy code keeps render chunks of its own. */
    public static ChunkRenderDispatcher.RenderChunk gameSectionAt(int x, int y, int z) {
        return null;
    }
}
