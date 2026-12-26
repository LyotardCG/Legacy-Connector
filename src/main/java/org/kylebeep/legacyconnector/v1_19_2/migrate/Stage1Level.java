package org.kylebeep.legacyconnector.v1_19_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;

/**
 * Forward stage C (1.19.2 -> 1.20.1), stage 1 rows for levels, entities and positions (forward/1.19.2/mc-calls.tsv). Each method stands for a 1.19.2
 * member the translated code called; the comment names it.
 */
public final class Stage1Level {
    private Stage1Level() {}

    /**
     * {@code entity.level} (a public field in 1.19.2, private since 1.20). The field itself, not {@code level()}: a 1.19.2 merchant's {@code getLevel()} has the
     * same SRG id as 1.20's {@code Entity.level()}, so a mob that implements {@code Merchant} overrides it with a method that reads this field.
     */
    public static Level level(Entity entity) {
        return entity.level;
    }

    /** {@code entity.onGround} (a public field in 1.19.2, private since 1.20): the field, as a mod's own {@code isOnGround()} may read it. */
    public static boolean onGround(Entity entity) {
        return entity.onGround;
    }

    /**
     * {@code entity.onGround = value}: what 1.21.1's {@code Entity.setOnGround(value)} does (the field and the supporting block that belongs to it), without
     * passing a mod's own override, which may be where this write stands.
     */
    public static void setOnGround(Entity entity, boolean value) {
        entity.setOnGroundWithMovement(value, null);
    }

    /** One coordinate of a subclass's {@code super(double, double, double)} of Vec3i/BlockPos (floored, as 1.19.2 did; the @special rows). */
    public static int floor(double v) {
        return Mth.floor(v);
    }

    /** {@code new Vec3i(double, double, double)} (floored; removed in 1.19.3). */
    public static Vec3i newVec3i(double x, double y, double z) {
        return new Vec3i(Mth.floor(x), Mth.floor(y), Mth.floor(z));
    }

    /** {@code BlockPos.offset(double, double, double)} (floored; removed in 1.19.3). */
    public static BlockPos offset(BlockPos pos, double x, double y, double z) {
        if (x == 0 && y == 0 && z == 0) return pos;
        return BlockPos.containing(pos.getX() + x, pos.getY() + y, pos.getZ() + z);
    }

    /**
     * The 1.19.2 block interaction an explosion asked for, as the level-wide interaction of 1.20+: NONE (KEEP after the field row) keeps blocks, BREAK
     * (DESTROY) drops everything, like TNT does by default, DESTROY (DESTROY_WITH_DECAY) drops with decay, like other block explosions by default.
     */
    static Level.ExplosionInteraction interaction(Explosion.BlockInteraction interaction) {
        if (interaction == null) return Level.ExplosionInteraction.NONE;
        return switch (interaction) {
            case KEEP -> Level.ExplosionInteraction.NONE;
            case DESTROY -> Level.ExplosionInteraction.TNT;
            default -> Level.ExplosionInteraction.BLOCK;
        };
    }

    /** {@code Level.explode(Entity, double, double, double, float, Explosion.BlockInteraction)}. */
    public static Explosion explode(Level level, Entity source, double x, double y, double z, float radius, Explosion.BlockInteraction interaction) {
        return level.explode(source, x, y, z, radius, interaction(interaction));
    }

    /** {@code Level.explode(Entity, double, double, double, float, boolean, Explosion.BlockInteraction)}. */
    public static Explosion explode(Level level, Entity source, double x, double y, double z, float radius, boolean fire,
            Explosion.BlockInteraction interaction) {
        return level.explode(source, x, y, z, radius, fire, interaction(interaction));
    }

    /** {@code Level.explode(Entity, DamageSource, ExplosionDamageCalculator, double, double, double, float, boolean, Explosion.BlockInteraction)}. */
    public static Explosion explode(Level level, Entity source, DamageSource damage, ExplosionDamageCalculator calculator, double x, double y, double z,
            float radius, boolean fire, Explosion.BlockInteraction interaction) {
        return level.explode(source, damage, calculator, x, y, z, radius, fire, interaction(interaction));
    }
}
