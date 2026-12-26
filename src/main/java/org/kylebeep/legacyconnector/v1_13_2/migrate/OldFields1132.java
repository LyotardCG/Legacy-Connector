package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Fields of entities and players that 1.14 dropped and 1.13.2 mods read and write; the values are kept by the mixins that implement the interfaces. */
public final class OldFields1132 {
    private OldFields1132() {}

    /** Every entity ({@code EntityFireImmunity1132Mixin}). */
    public interface OfEntity {
        /** What a mod set, or null: the entity type decides. */
        Boolean legacyconnector$immuneToFire();

        void legacyconnector$setImmuneToFire(boolean immune);
    }

    /** Every player ({@code PlayerOldFields1132Mixin}). */
    public interface OfPlayer {
        BlockPos legacyconnector$bed();

        void legacyconnector$setBed(BlockPos pos);

        float legacyconnector$sleepOffsetY();

        void legacyconnector$setSleepOffsetY(float offset);
    }

    /** {@code entity.isImmuneToFire}: a field of each entity, which its constructor or anyone else set; the type's since 1.14. */
    public static boolean immuneToFire(Entity entity) {
        return entity.fireImmune();
    }

    public static void setImmuneToFire(Entity entity, boolean immune) {
        if (entity instanceof OfEntity old) old.legacyconnector$setImmuneToFire(immune);
    }

    /** {@code player.bedLocation}: the bed the player sleeps in, and after waking the last one. 1.14's sleeping position is empty for one who is awake. */
    public static BlockPos bedLocation(Player player) {
        return player.getSleepingPos().orElseGet(() -> player instanceof OfPlayer old ? old.legacyconnector$bed() : null);
    }

    /** A written bed never puts a player who is awake to sleep: since 1.14 having a sleeping position is what sleeping means. */
    public static void setBedLocation(Player player, BlockPos pos) {
        if (player instanceof OfPlayer old) old.legacyconnector$setBed(pos);
        if (pos != null && player.isSleeping()) player.setSleepingPos(pos);
    }

    /** {@code player.renderOffsetY}: how much higher a sleeping player is drawn. The game itself never set it. */
    public static float renderOffsetY(Player player) {
        return player instanceof OfPlayer old ? old.legacyconnector$sleepOffsetY() : 0;
    }

    public static void setRenderOffsetY(Player player, float offset) {
        if (player instanceof OfPlayer old) old.legacyconnector$setSleepOffsetY(offset);
    }
}
