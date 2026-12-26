package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.kylebeep.legacyconnector.v1_12_2.bridge.LevelEvents1122;
import org.kylebeep.legacyconnector.v1_7_10.bridge.LevelEvents1710;

/**
 * World effects of 1.7.10 and 1.12.2 that 1.21.1's {@code LevelRenderer.levelEvent} dropped or shows another way. The server sends them as a level event
 * under a number of the layer's own (the old number with the version in the upper half), so that they reach the same players as any other effect, and the
 * client shows what the old game showed ({@code LegacyLevelEvents1201Mixin}).
 */
public final class OldLevelEvents {
    private OldLevelEvents() {}

    public static final int V1710 = 0x17100000;
    public static final int V1122 = 0x11220000;

    /** Shows one of the layer's own effects; every other number is left alone. */
    public static void show(Level level, int type, BlockPos pos, int data) {
        switch (type & 0xFFFF0000) {
            case V1710 -> LevelEvents1710.show(level, type & 0xFFFF, pos, data);
            case V1122 -> LevelEvents1122.show(level, type & 0xFFFF, pos, data);
            default -> { }
        }
    }

    /** Smoke out of a dispenser, the same in both versions: {@code data} is {@code (dx + 1) + (dz + 1) * 3}, and it sinks a little. */
    static void smoke(LevelAccessor level, RandomSource random, BlockPos pos, int data) {
        int dx = data % 3 - 1;
        int dz = data / 3 % 3 - 1;
        double x = pos.getX() + dx * 0.6D + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + dz * 0.6D + 0.5D;
        for (int i = 0; i < 10; i++) {
            double speed = random.nextDouble() * 0.2D + 0.01D;
            double px = x + dx * 0.01D + (random.nextDouble() - 0.5D) * dz * 0.5D;
            double py = y + (random.nextDouble() - 0.5D) * 0.5D;
            double pz = z + dz * 0.01D + (random.nextDouble() - 0.5D) * dx * 0.5D;
            double vx = dx * speed + random.nextGaussian() * 0.01D;
            double vy = -0.03D + random.nextGaussian() * 0.01D;
            double vz = dz * speed + random.nextGaussian() * 0.01D;
            level.addParticle(ParticleTypes.SMOKE, px, py, pz, vx, vy, vz);
        }
    }

    /** {@link #smoke} for the versions' own {@code show}. */
    public static void smoke(Level level, BlockPos pos, int data) {
        smoke(level, level.random, pos, data);
    }

    /** One of a door's sounds: volume 1, pitch 0.9 to 1. */
    public static void door(Level level, BlockPos pos, SoundEvent sound) {
        level.playLocalSound(pos, sound, SoundSource.BLOCKS, 1.0F, level.random.nextFloat() * 0.1F + 0.9F, false);
    }
}
