package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Turned1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A structure turns the block entities of 1.13 to 1.16 mods after loading them ({@link Turned1165}). */
@Mixin(StructureTemplate.class)
public abstract class TemplateTurn1165Mixin {
    @WrapOperation(method = "placeInWorld", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity;loadWithComponents(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V"))
    private void legacyconnector$turn(BlockEntity placed, CompoundTag tag, HolderLookup.Provider registries, Operation<Void> original, ServerLevelAccessor level,
            BlockPos offset, BlockPos pos, StructurePlaceSettings settings, RandomSource random, int flags) {
        original.call(placed, tag, registries);
        Turned1165.turn(placed, settings.getMirror(), settings.getRotation());
    }
}
