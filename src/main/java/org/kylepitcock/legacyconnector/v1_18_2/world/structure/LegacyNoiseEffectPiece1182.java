package org.kylepitcock.legacyconnector.v1_18_2.world.structure;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;

/**
 * Implemented by a 1.18.2 structure piece class that overrides {@code getNoiseEffect()} (forward/1.18.2/mc-bridges.tsv, {@code mark:}): the
 * beardifier asks the piece, through NeoForge's {@link PieceBeardifierModifier}, for the effect it chose, over its bounding box as 1.18.2 did.
 * The structure still has to adapt the terrain at all (1.18.2's {@code adaptNoise}, 1.19's terrain adaptation of the structure).
 */
public interface LegacyNoiseEffectPiece1182 extends PieceBeardifierModifier {
    NoiseEffect1182 getNoiseEffect();

    @Override
    default TerrainAdjustment getTerrainAdjustment() {
        NoiseEffect1182 effect = getNoiseEffect();
        return effect == null ? TerrainAdjustment.NONE : effect.adjustment();
    }

    @Override
    default BoundingBox getBeardifierBox() {
        return ((StructurePiece) this).getBoundingBox();
    }

    @Override
    default int getGroundLevelDelta() {
        return this instanceof PoolElementStructurePiece pool ? pool.getGroundLevelDelta() : 0;
    }
}
