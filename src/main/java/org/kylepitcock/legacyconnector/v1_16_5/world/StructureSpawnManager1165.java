package org.kylepitcock.legacyconnector.v1_16_5.world;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Forge 36's {@code net.minecraftforge.common.world.StructureSpawnManager} (forward/1.16.5 forge-classes.tsv): NeoForge dropped it, since the structure's
 * own spawn overrides took its place (the lists 1.16 mods gather in {@code StructureSpawnListGatherEvent} become those overrides, see
 * {@code StructureSpawnListGatherEvent1182}). A mod chunk generator's {@code getMobsAt} asks it for the spawns of the structure at a spot.
 */
public final class StructureSpawnManager1165 {
    private StructureSpawnManager1165() {
    }

    /**
     * The spawn list of the first structure at {@code pos} that overrides the category's spawns (inside one of its pieces, or inside its box, as the
     * override says), or {@code null} when none does: the caller then takes its own or the biome's spawns, as with Forge 36. As there, only a structure
     * with spawns of some category counts (Forge 36 kept a structure only when its gathered spawn lists were not all empty); its list of this
     * category may be empty (no spawns of the category inside it).
     */
    public static List<?> getStructureSpawns(StructureManager structures, MobCategory category, BlockPos pos) {
        for (Map.Entry<Structure, ?> e : structures.getAllStructuresAt(pos).entrySet()) {
            Structure structure = e.getKey();
            Map<MobCategory, StructureSpawnOverride> overrides = structure.spawnOverrides();
            if (overrides.values().stream().allMatch(o -> o.spawns().isEmpty())) continue;
            StructureSpawnOverride override = overrides.get(category);
            if (override == null) continue;
            StructureStart start = override.boundingBox() == StructureSpawnOverride.BoundingBoxType.PIECE
                    ? structures.getStructureWithPieceAt(pos, structure) : structures.getStructureAt(pos, structure);
            if (start.isValid()) return override.spawns().unwrap();
        }
        return null;
    }
}
