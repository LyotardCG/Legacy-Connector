package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.HolderCompat;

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
}
