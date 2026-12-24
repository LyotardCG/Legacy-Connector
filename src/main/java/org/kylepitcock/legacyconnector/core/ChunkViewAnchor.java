package org.kylepitcock.legacyconnector.core;

/**
 * Implemented by every {@code LevelChunk} (mixin {@code LevelChunkViewAnchorMixin}): holds the legacy {@code Chunk} view of the chunk for as long as the
 * chunk lives. 1.7.10 had one Chunk object per loaded chunk and mods keep weak maps keyed by it (MalisisCore's lists of blocks reaching into other
 * chunks' cells); a view built anew per call was collected and took its entry with it.
 */
public interface ChunkViewAnchor {
    Object mcc$anchoredView();

    void mcc$anchorView(Object view);
}
