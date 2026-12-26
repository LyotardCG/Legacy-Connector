package org.kylebeep.legacyconnector.v1_14_4.migrate;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.kylebeep.legacyconnector.v1_16_5.world.ChunkBiomeContainer1165;

/**
 * 1.14's biomes of a chunk: one for each of its 256 columns, {@code z << 4 | x}, from the bottom to the top. They are cells of 4x4x4 blocks now, so a column
 * answers the biome at sea level. Mods write into the array itself ({@code chunk.getBiomes()[i] = biome}); an array store cannot be hooked, so the
 * columns that changed go into every cell above and below them at the end of the level's tick, through 1.16's container ({@link ChunkBiomeContainer1165}).
 * Four by four columns share a cell: the last one written decides.
 */
public final class ChunkBiomes1144 {
    /** The cell of sea level, block 63. */
    private static final int SEA = 63 >> 2;
    private static final Map<ChunkAccess, Columns> BY_CHUNK = Collections.synchronizedMap(new WeakHashMap<>());
    /** Arrays handed out since their level's last tick ended. */
    private static final java.util.Set<Columns> RECENT = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static volatile boolean listening;

    private ChunkBiomes1144() {}

    /** The array a mod holds and what the chunk had when it was last compared. */
    private static final class Columns {
        final WeakReference<ChunkAccess> chunk;
        final Biome[] now = new Biome[256];
        final Biome[] synced = new Biome[256];

        Columns(ChunkAccess chunk) {
            this.chunk = new WeakReference<>(chunk);
        }

        synchronized void read(ChunkAccess chunk) {
            for (int i = 0; i < 256; i++) now[i] = synced[i] = at(chunk, i % 16, i / 16);
        }

        synchronized void write(ChunkAccess chunk) {
            ChunkBiomeContainer1165 cells = null;
            for (int i = 0; i < 256; i++) {
                if (now[i] == synced[i] || now[i] == null) continue;
                if (cells == null) cells = ChunkBiomeContainer1165.of(chunk);
                fill(cells, i, now[i]);
                synced[i] = now[i];
            }
            if (cells != null) cells.flush();
        }
    }

    /** Null for a chunk whose biomes are not made yet. */
    private static Biome at(ChunkAccess chunk, int x, int z) {
        try {
            return chunk.getNoiseBiome(QuartPos.fromBlock(x), SEA, QuartPos.fromBlock(z)).value();
        } catch (IllegalStateException e) {
            return null;
        }
    }

    private static void fill(ChunkBiomeContainer1165 cells, int column, Biome biome) {
        int cell = (column / 16 >> 2) << 2 | column % 16 >> 2;
        for (int y = 0; y < 64; y++) cells.biomes[y << 4 | cell] = biome;
    }

    /** {@code chunk.getBiomes()}. */
    public static Biome[] getBiomes(ChunkAccess chunk) {
        Columns columns = BY_CHUNK.computeIfAbsent(chunk, Columns::new);
        columns.write(chunk);
        columns.read(chunk);
        if (chunk instanceof LevelChunk) {
            RECENT.add(columns);
            listen();
        }
        return columns.now;
    }

    /** {@code chunk.setBiomes(biomes)}: 1.14 kept the array it was given. */
    public static void setBiomes(ChunkAccess chunk, Biome[] biomes) {
        if (biomes == null) return;
        ChunkBiomeContainer1165 cells = ChunkBiomeContainer1165.of(chunk);
        for (int i = 0; i < Math.min(256, biomes.length); i++) if (biomes[i] != null) fill(cells, i, biomes[i]);
        cells.flush();
    }

    /** {@code chunk.getBiome(pos)}, only the column counted. */
    public static Biome getBiome(ChunkAccess chunk, BlockPos pos) {
        return at(chunk, pos.getX(), pos.getZ());
    }

    private static synchronized void listen() {
        if (listening) return;
        listening = true;
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            for (Columns columns : RECENT) {
                ChunkAccess chunk = columns.chunk.get();
                if (chunk instanceof LevelChunk live && live.getLevel() != e.getLevel()) continue;
                RECENT.remove(columns);
                if (chunk != null) columns.write(chunk);
            }
        });
    }
}
