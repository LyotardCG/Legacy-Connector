package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * 1.20.1's {@code ChunkHolder.ChunkLoadingFailure} (1.20.5 replaced the {@code Either<chunk, failure>} futures with {@code ChunkResult}): the failure
 * side of the Either the layer builds from a {@code ChunkResult}, so a mod's {@code either.map(chunk -> ..., failure -> ...)} gets an object of the
 * type its lambda declares. 1.20.1 failed every chunk future with {@link #UNLOADED}.
 */
public interface LegacyChunkLoadingFailure {
    LegacyChunkLoadingFailure UNLOADED = new LegacyChunkLoadingFailure() {
        @Override
        public String toString() {
            return "UNLOADED";
        }
    };
}
