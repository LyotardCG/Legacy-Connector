package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.BaseSpawner;
import org.kylebeep.legacyconnector.core.worldgen.LegacySpawnerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Mods for 1.17 and older fill a spawner by loading data they built themselves ({@code SpawnData: {id, ...}}, {@code SpawnPotentials: [{Entity, Weight}]}),
 * on the spawner or on its block entity. The game refuses that shape ("Invalid SpawnData") and would spawn nothing; it is read in the present one.
 */
@Mixin(BaseSpawner.class)
public abstract class SpawnerOldDataMixin {
    @ModifyVariable(method = "load(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/nbt/CompoundTag;)V", at = @At("HEAD"), argsOnly = true)
    private CompoundTag legacyconnector$oldShape(CompoundTag tag) {
        return LegacySpawnerData.present(tag);
    }
}
