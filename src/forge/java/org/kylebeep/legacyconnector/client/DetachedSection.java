package org.kylebeep.legacyconnector.client;

import net.minecraft.core.BlockPos;

/**
 * Forge 1.20.1 version: a render chunk a mod keeps outside the game's grid, for a second view of its own.
 * shortcut: it holds its place and dirty mark only, nothing is compiled or drawn ({@link SecondWorldView#renderWorld} draws no whole views);
 * port upstream's section compiler use when a hosted mod's camera view matters.
 */
public final class DetachedSection {
    private int x, y, z;
    private boolean dirty = true;

    private DetachedSection(int x, int y, int z) {
        moveTo(x, y, z);
    }

    public static DetachedSection create(Object owner, int x, int y, int z) {
        return new DetachedSection(x, y, z);
    }

    public void moveTo(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
        dirty = true;
    }

    public void markDirty() {
        dirty = true;
    }

    public boolean isDirty() {
        return dirty;
    }

    public BlockPos origin() {
        return new BlockPos(x, y, z);
    }

    public void releaseBuffers() {
        dirty = true;
    }

    public void release() {}

    /** The last compile's result: none, sections are not compiled. */
    public net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.CompiledChunk compiled() {
        return null;
    }
}
