package org.kylebeep.legacyconnector.v1_18_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.phys.Vec3;
import org.kylebeep.legacyconnector.v1_20_1.migrate.HolderCompat;

/**
 * 1.17/1.18's short {@code LevelAccessor.gameEvent} overloads, which 1.19 removed: {@code gameEvent(event, pos)} had no source entity, and
 * {@code gameEvent(source, event, target)} and {@code gameEvent(event, target)} used the target entity's block position. Each is the full form
 * they called. Rows: {@code forward/1.18.2/mc-calls.tsv}.
 */
public final class GameEvents1182 {
    private GameEvents1182() {}

    public static void gameEvent(LevelAccessor level, GameEvent event, BlockPos pos) {
        HolderCompat.gameEvent(level, null, event, pos);
    }

    public static void gameEvent(LevelAccessor level, Entity source, GameEvent event, Entity target) {
        HolderCompat.gameEvent(level, source, event, target.blockPosition());
    }

    public static void gameEvent(LevelAccessor level, GameEvent event, Entity target) {
        HolderCompat.gameEvent(level, null, event, target.blockPosition());
    }

    /** {@code Entity.gameEvent(event, source, pos)}: the event at a position, from the given source, in the entity's level. */
    public static void entityGameEvent(Entity self, GameEvent event, Entity source, BlockPos pos) {
        HolderCompat.gameEvent(self.level(), source, event, pos);
    }

    /** {@code Entity.gameEvent(event, pos)}: the entity itself is the source. */
    public static void entityGameEvent(Entity self, GameEvent event, BlockPos pos) {
        HolderCompat.gameEvent(self.level(), self, event, pos);
    }

    /** {@code EntityBlock.getListener(level, blockEntity)} of 1.17 and 1.18: 1.19 takes the server's level, and asks nothing on a client (neither did 1.18.2's chunk). */
    public static GameEventListener getListener(EntityBlock block, Level level, BlockEntity blockEntity) {
        return level instanceof ServerLevel server ? block.getListener(server, blockEntity) : null;
    }

    /** The interface's own body, for a super call: no listener. */
    public static GameEventListener noListener(EntityBlock block, Level level, BlockEntity blockEntity) {
        return null;
    }

    /** The entity an event came from, as a 1.18.2 listener was handed it (null: none). */
    public static Entity source(GameEvent.Context context) {
        return context.sourceEntity();
    }

    /** The block an event happened in, as a 1.18.2 listener was handed it. */
    public static BlockPos position(Vec3 position) {
        return BlockPos.containing(position);
    }

    /** Forge 37 to 40's {@code VanillaGameEvent.getEventPosition()}: the block; Forge 41 answers the exact position. */
    public static BlockPos eventPosition(net.neoforged.neoforge.event.VanillaGameEvent event) {
        return BlockPos.containing(event.getEventPosition());
    }
}
