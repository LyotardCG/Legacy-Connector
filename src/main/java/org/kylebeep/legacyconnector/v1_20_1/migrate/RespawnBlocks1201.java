package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Forge's respawn position of a block that is a bed without being a {@code BedBlock}: {@code getBedSpawnPosition} (Forge 36),
 * {@code getRespawnPosition(state, type, level, pos, orientation, sleeper)} (37 to 47). NeoForge's has no sleeper and answers with the angle too.
 */
public final class RespawnBlocks1201 {
    private RespawnBlocks1201() {
    }

    /** The mod's answer as NeoForge's; the player keeps looking south, as a legacy answer had no angle. */
    public static Optional<ServerPlayer.RespawnPosAngle> withAngle(Optional<Vec3> position) {
        return position == null ? Optional.empty() : position.map(p -> new ServerPlayer.RespawnPosAngle(p, 0.0F));
    }

    /** Forge's default ({@code super.getRespawnPosition(...)}): a free place beside the bed. */
    public static Optional<Vec3> defaultPosition(Block block, BlockState state, EntityType<?> type, LevelReader level, BlockPos pos, float orientation,
            LivingEntity sleeper) {
        if (!(level instanceof Level l) || !state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return Optional.empty();
        return BedBlock.findStandUpPosition(type, l, pos, state.getValue(BlockStateProperties.HORIZONTAL_FACING), orientation);
    }

    /** The same with Forge 36's order of the arguments. */
    public static Optional<Vec3> defaultPosition1165(Block block, EntityType<?> type, BlockState state, LevelReader level, BlockPos pos, float orientation,
            LivingEntity sleeper) {
        return defaultPosition(block, state, type, level, pos, orientation, sleeper);
    }
}
