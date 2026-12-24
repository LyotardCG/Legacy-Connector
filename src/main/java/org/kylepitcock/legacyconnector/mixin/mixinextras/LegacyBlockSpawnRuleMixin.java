package org.kylepitcock.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Hooks1165;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacySpawnRuleSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge replaced the on-ground spawn check's {@code state.isValidSpawn(world, below, type)} about the block under the mob with a block method that mods
 * override: {@code canCreatureSpawn(state, world, below, ON_GROUND, type)} in Forge 36, {@code isValidSpawn(state, level, below, ON_GROUND, type)} in
 * Forge 40-47. That was the only place Forge asked it (the mob's own spawn rule and nether portals kept the plain predicate). 1.21.1 has no such block
 * method: a block whose class overrides one ({@link Hooks1165.CreatureSpawn}, {@link LegacySpawnRuleSource}, marked by the loader) is asked at the same
 * place. Spawners, natural and chunk spawning all go through this check.
 */
@Mixin(targets = "net.minecraft.world.entity.SpawnPlacementTypes$1")
public abstract class LegacyBlockSpawnRuleMixin {
    @WrapOperation(method = "isSpawnPositionOk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isValidSpawn("
            + "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/EntityType;)Z"), require = 0)
    private boolean legacyconnector$blockSpawnRule(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> type, Operation<Boolean> original) {
        if (state.getBlock() instanceof Hooks1165.CreatureSpawn own) return own.canCreatureSpawn(state, level, pos, SpawnPlacementTypes.ON_GROUND, type);
        if (state.getBlock() instanceof LegacySpawnRuleSource own) return own.isValidSpawn(state, level, pos, SpawnPlacementTypes.ON_GROUND, type);
        return original.call(state, level, pos, type);
    }
}
