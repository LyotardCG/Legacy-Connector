package org.kylepitcock.legacyconnector.mixin;

import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The protected parts of a structure placement, kept when StructureSpacing1165 gives it a 1.16 dimension's grid. */
@Mixin(StructurePlacement.class)
public interface StructurePlacementAccess {
    @Invoker("locateOffset")
    Vec3i legacyconnector$locateOffset();

    @Invoker("frequencyReductionMethod")
    StructurePlacement.FrequencyReductionMethod legacyconnector$frequencyReductionMethod();

    @Invoker("frequency")
    float legacyconnector$frequency();

    @Invoker("salt")
    int legacyconnector$salt();

    @Invoker("exclusionZone")
    Optional<StructurePlacement.ExclusionZone> legacyconnector$exclusionZone();
}
