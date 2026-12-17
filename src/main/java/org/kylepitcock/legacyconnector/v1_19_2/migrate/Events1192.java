package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * Forge 1.19.2 events that Forge 1.20 replaced, for the members that have no same-named counterpart (rows in {@code forward/1.19.2/mc-calls.tsv}).
 * {@code LivingSpawnEvent.CheckSpawn} is {@code MobSpawnEvent.PositionCheck} now (the check whether a mob may spawn at a position, with the same
 * ALLOW/DENY result), {@code SpecialSpawn} is {@code FinalizeSpawnEvent} and {@code AllowDespawn} is {@code MobDespawnEvent} (mc-classes.tsv).
 */
public final class Events1192 {
    private Events1192() {
    }

    /** {@code CheckSpawn.isSpawner()}: the spawn comes from a spawner block or minecart. */
    public static boolean isSpawner(MobSpawnEvent.PositionCheck event) {
        return event.getSpawner() != null;
    }

    /**
     * {@code new CheckSpawn(mob, level, x, y, z, spawner, reason)}: a mod that asks the other mods whether its own spawn may happen. The position is the mob's
     * own (PositionCheck reads it from the mob, which the 1.19.2 callers had placed there); a level that is not a server level has no spawn checks.
     */
    public static MobSpawnEvent.PositionCheck newPositionCheck(Mob mob, LevelAccessor level, double x, double y, double z, BaseSpawner spawner, MobSpawnType reason) {
        ServerLevelAccessor server = level instanceof ServerLevelAccessor s ? s : mob.level() instanceof ServerLevelAccessor s2 ? s2 : null;
        if (server == null) throw new IllegalArgumentException("a spawn check needs a server level, got " + level);
        return new MobSpawnEvent.PositionCheck(mob, server, reason, spawner);
    }
}
