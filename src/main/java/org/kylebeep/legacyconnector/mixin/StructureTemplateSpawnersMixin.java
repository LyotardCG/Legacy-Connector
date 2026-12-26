package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.datafixers.DataFixer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.kylebeep.legacyconnector.core.worldgen.LegacySpawnerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A structure template older than 1.18 keeps the spawners of mod mobs in the old shape after the data fixer ({@link LegacySpawnerData}): they are
 * completed right after the fixer ran, before the template reads its blocks.
 */
@Mixin(StructureTemplateManager.class)
public abstract class StructureTemplateSpawnersMixin {
    @WrapOperation(method = "readStructure(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/datafix/DataFixTypes;updateToCurrentVersion(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;I)Lnet/minecraft/nbt/CompoundTag;"))
    private CompoundTag legacyconnector$spawners(DataFixTypes type, DataFixer fixer, CompoundTag tag, int version, Operation<CompoundTag> original) {
        return org.kylebeep.legacyconnector.v1_12_2.bridge.StructurePalette1122.fixed(tag, version,
                t -> LegacySpawnerData.completeTemplate(original.call(type, fixer, t, version), version));
    }
}
