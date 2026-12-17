package org.kylepitcock.legacyconnector.v1_17_1.world.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePieceAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Minecraft 1.17.1's {@code StructureStart}: a mod's start adds the structure's pieces in {@link #generatePieces}. 1.18 replaced it by the piece
 * generator (1.21.1's {@code StructureStart} is the placed result and final); this stand-in is what a 1.17 mod extends, run by {@link StructureFeature1171}
 * when a chunk starts the structure. A start the world hands back (locate, structure queries) is 1.21.1's, not this class.
 */
public abstract class StructureStart1171<C extends FeatureConfiguration> implements StructurePieceAccessor {
    protected final List<StructurePiece> pieces = new ArrayList<>();
    protected final WorldgenRandom random;
    private final StructureFeature1171<C> feature;
    private final ChunkPos chunkPos;
    private int references;

    public StructureStart1171(StructureFeature1171<C> feature, ChunkPos chunkPos, int references, long seed) {
        this.feature = feature;
        this.chunkPos = chunkPos;
        this.references = references;
        this.random = new WorldgenRandom(new LegacyRandomSource(0L));
        this.random.setLargeFeatureSeed(seed, chunkPos.x, chunkPos.z);
    }

    public abstract void generatePieces(RegistryAccess registries, ChunkGenerator generator, StructureTemplateManager templates, ChunkPos chunk, Biome biome,
            C config, LevelHeightAccessor level);

    @Override
    public void addPiece(StructurePiece piece) {
        pieces.add(piece);
    }

    @Override
    public StructurePiece findCollisionPiece(BoundingBox box) {
        return StructurePiece.findCollisionPiece(pieces, box);
    }

    public BoundingBox getBoundingBox() {
        return BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox)::iterator)
                .orElseGet(() -> new BoundingBox(chunkPos.getMinBlockX(), 0, chunkPos.getMinBlockZ(), chunkPos.getMaxBlockX(), 0, chunkPos.getMaxBlockZ()));
    }

    public List<StructurePiece> getPieces() {
        return pieces;
    }

    public ChunkPos getChunkPos() {
        return chunkPos;
    }

    public StructureFeature1171<C> getFeature() {
        return feature;
    }

    public int getReferences() {
        return references;
    }

    public boolean isValid() {
        return !pieces.isEmpty();
    }

    public BlockPos getLocatePos() {
        return new BlockPos(chunkPos.getMinBlockX(), 0, chunkPos.getMinBlockZ());
    }

    /** 1.17: moves every piece down so the structure's top lies at least {@code offset} below sea level (mineshafts, monuments). */
    protected void moveBelowSeaLevel(int seaLevel, int minY, Random random, int offset) {
        int top = seaLevel - offset;
        BoundingBox box = getBoundingBox();
        int y = box.getYSpan() + minY + 1;
        if (y < top) y += random.nextInt(top - y);
        offsetPiecesVertically(y - box.maxY());
    }

    /** 1.17: moves every piece to a random height between {@code minY} and {@code maxY}. */
    protected void moveInsideHeights(Random random, int minY, int maxY) {
        BoundingBox box = getBoundingBox();
        int room = maxY - minY + 1 - box.getYSpan();
        int y = room > 1 ? minY + random.nextInt(room) : minY;
        offsetPiecesVertically(y - box.minY());
    }

    protected void offsetPiecesVertically(int dy) {
        for (StructurePiece piece : pieces) piece.move(0, dy, 0);
    }
}
