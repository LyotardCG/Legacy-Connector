package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.phys.Vec3;

/**
 * Minecraft 1.15.2's {@code Dimension} (forward stage A0 renames the class to this one): the per-level object behind {@code world.getDimension()}, with
 * the dimension's rules (sky light, ceiling, time of day, fog) and Forge's {@code IForgeDimension} defaults. 1.16 moved those rules into the data-driven
 * {@link DimensionType} and dropped the class. {@code world.getDimension()} answers a {@link View} of the level ({@link Dims1152#dimension}), which
 * reads the rules from the level's 1.21.1 dimension type.
 *
 * <p>A mod's own subclass (a 1.15 custom dimension) still links and can be constructed, but 1.21.1 never asks it for anything: 1.15 dimensions were
 * created by {@code ModDimension} factories, which 1.21.1's data-driven dimensions have no place for (see docs/wiki/Legacy-1.15.2.md, limits).
 */
public abstract class LegacyDimension1152 {
    /** Vanilla's table (the same in 1.15.2 and 1.21.1), written out so this class's initialiser does not load DimensionType. */
    protected static final float[] MOON_BRIGHTNESS_PER_PHASE = {1.0F, 0.75F, 0.5F, 0.25F, 0.0F, 0.25F, 0.5F, 0.75F};

    protected final Level level;
    private final LegacyDimensionType1152 type;
    protected boolean ultraWarm;
    protected boolean hasCeiling;
    protected final float[] brightnessRamp = new float[16];
    private final float[] sunriseCol = new float[4];

    protected LegacyDimension1152(Level level, LegacyDimensionType1152 type, float ambient) {
        this.level = level;
        this.type = type;
        for (int i = 0; i <= 15; i++) {
            float f = i / 15.0F;
            float f1 = f / (4.0F - 3.0F * f);
            brightnessRamp[i] = net.minecraft.util.Mth.lerp(ambient, f1, 1.0F);
        }
    }

    public LegacyDimensionType1152 getType() {
        return type;
    }

    public int getMoonPhase(long dayTime) {
        return (int) (dayTime / 24000L % 8L + 8L) % 8;
    }

    /** 1.15's sunrise colour (the same formula 1.21.1's DimensionSpecialEffects uses). */
    public float[] getSunriseColor(float timeOfDay, float partialTicks) {
        float f1 = net.minecraft.util.Mth.cos(timeOfDay * ((float) Math.PI * 2F)) - 0.0F;
        if (f1 >= -0.4F && f1 <= 0.4F) {
            float f3 = (f1 + 0.0F) / 0.4F * 0.5F + 0.5F;
            float f4 = 1.0F - (1.0F - net.minecraft.util.Mth.sin(f3 * (float) Math.PI)) * 0.99F;
            f4 = f4 * f4;
            sunriseCol[0] = f3 * 0.3F + 0.7F;
            sunriseCol[1] = f3 * f3 * 0.7F + 0.2F;
            sunriseCol[2] = f3 * f3 * 0.0F + 0.2F;
            sunriseCol[3] = f4;
            return sunriseCol;
        }
        return null;
    }

    public float getCloudHeight() {
        return 128.0F;
    }

    public boolean hasGround() {
        return true;
    }

    public BlockPos getDimensionSpecificSpawn() {
        return null;
    }

    public double getClearColorScale() {
        return 0.03125D;
    }

    public boolean isUltraWarm() {
        return ultraWarm;
    }

    public boolean isHasSkyLight() {
        return type == null || type.hasSkyLight();
    }

    public boolean isHasCeiling() {
        return hasCeiling;
    }

    public float getBrightness(int light) {
        return brightnessRamp[Math.max(0, Math.min(15, light))];
    }

    public WorldBorder createWorldBorder() {
        return new WorldBorder();
    }

    public void saveData() {}

    public void tick() {}

    public abstract ChunkGenerator createRandomLevelGenerator();

    public abstract BlockPos getSpawnPosInChunk(ChunkPos chunk, boolean checkValid);

    public abstract BlockPos getValidSpawnPosition(int x, int z, boolean checkValid);

    public abstract float getTimeOfDay(long dayTime, float partialTicks);

    public abstract boolean isNaturalDimension();

    public abstract Vec3 getFogColor(float celestialAngle, float partialTicks);

    public abstract boolean mayRespawn();

    public abstract boolean isFoggyAt(int x, int z);

    // ------------------------------------------------------------------ Forge 1.15's IForgeDimension

    public LegacyDimension1152 getDimension() {
        return this;
    }

    public Level getWorld() {
        return level;
    }

    public double getMovementFactor() {
        return level != null ? level.dimensionType().coordinateScale() : 1.0D;
    }

    public boolean isDaytime() {
        return level != null && level.isDay();
    }

    public float getCurrentMoonPhaseFactor(long time) {
        return MOON_BRIGHTNESS_PER_PHASE[getMoonPhase(time)];
    }

    public long getSeed() {
        return level instanceof net.minecraft.server.level.ServerLevel s ? s.getSeed() : 0L;
    }

    public long getWorldTime() {
        return level != null ? level.getDayTime() : 0L;
    }

    public void setWorldTime(long time) {
        if (level instanceof net.minecraft.server.level.ServerLevel s) s.setDayTime(time);
    }

    public BlockPos getSpawnPoint() {
        return level != null ? level.getSharedSpawnPos() : BlockPos.ZERO;
    }

    public void setSpawnPoint(BlockPos pos) {
        if (level instanceof net.minecraft.server.level.ServerLevel s) s.setDefaultSpawnPos(pos, 0.0F);
    }

    public boolean canMineBlock(Player player, BlockPos pos) {
        return level == null || level.mayInteract(player, pos);
    }

    public boolean isHighHumidity(BlockPos pos) {
        return level != null && level.isRainingAt(pos);
    }

    public int getHeight() {
        return level != null ? level.getMaxBuildHeight() : 256;
    }

    public int getActualHeight() {
        return level != null ? level.dimensionType().logicalHeight() : 256;
    }

    public int getSeaLevel() {
        return level != null ? level.getSeaLevel() : 63;
    }

    public double getHorizonHeight() {
        // 1.15: the sea level for normal worlds (1.21.1 asks the client level data; common code must not load client classes)
        return level != null ? level.getSeaLevel() : 63.0D;
    }

    public boolean shouldMapSpin(String entity, double x, double z, double rotation) {
        return type == LegacyDimensionType1152.THE_END;
    }

    public LegacyDimensionType1152 getRespawnDimension(net.minecraft.server.level.ServerPlayer player) {
        return mayRespawn() ? type : LegacyDimensionType1152.OVERWORLD;
    }

    public void resetRainAndThunder() {
        if (level instanceof net.minecraft.server.level.ServerLevel s) s.setWeatherParameters(0, 0, false, false);
    }

    // ------------------------------------------------------------------ the dimension of a 1.21.1 level

    private static final Map<Level, View> VIEWS = java.util.Collections.synchronizedMap(new WeakHashMap<>());

    /** The {@code Dimension} of a level: its 1.21.1 dimension type answers the rules. */
    static LegacyDimension1152 viewOf(Level level) {
        return VIEWS.computeIfAbsent(level, l -> {
            if (l.dimension() == Level.NETHER) return new Nether(l, LegacyDimensionType1152.NETHER);
            if (l.dimension() == Level.END) return new End(l, LegacyDimensionType1152.THE_END);
            if (l.dimension() == Level.OVERWORLD) return new Overworld(l, LegacyDimensionType1152.OVERWORLD);
            return new View(l, LegacyDimensionType1152.of(l));
        });
    }

    /** {@code world.getDimension()} of a 1.21.1 level. The three vanilla dimensions get their 1.15 subclass, so {@code instanceof} tests hold. */
    public static class View extends LegacyDimension1152 {
        public View(Level level, LegacyDimensionType1152 type) {
            super(level, type, level.dimensionType().ambientLight());
            this.ultraWarm = level.dimensionType().ultraWarm();
            this.hasCeiling = level.dimensionType().hasCeiling();
        }

        @Override
        public ChunkGenerator createRandomLevelGenerator() {
            return level instanceof net.minecraft.server.level.ServerLevel s ? s.getChunkSource().getGenerator() : null;
        }

        @Override
        public BlockPos getSpawnPosInChunk(ChunkPos chunk, boolean checkValid) {
            return null;
        }

        @Override
        public BlockPos getValidSpawnPosition(int x, int z, boolean checkValid) {
            return null;
        }

        @Override
        public float getTimeOfDay(long dayTime, float partialTicks) {
            return level.dimensionType().timeOfDay(dayTime);
        }

        @Override
        public int getMoonPhase(long dayTime) {
            return level.dimensionType().moonPhase(dayTime);
        }

        @Override
        public boolean isNaturalDimension() {
            return level.dimensionType().natural();
        }

        @Override
        public Vec3 getFogColor(float celestialAngle, float partialTicks) {
            float f = net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.cos(celestialAngle * ((float) Math.PI * 2F)) * 2.0F + 0.5F, 0.0F, 1.0F);
            return new Vec3(0.7529412F * (f * 0.94F + 0.06F), 0.84705883F * (f * 0.94F + 0.06F), 1.0F * (f * 0.91F + 0.09F));
        }

        @Override
        public boolean mayRespawn() {
            return level.dimensionType().bedWorks();
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return false;
        }

        @Override
        public boolean hasGround() {
            return level.dimensionType().natural();
        }

        @Override
        public boolean isHasSkyLight() {
            return level.dimensionType().hasSkyLight();
        }
    }

    /** 1.15's {@code NormalDimension} (the overworld; mc-classes.tsv renames the class to this one). */
    public static class Overworld extends View {
        public Overworld(Level level, LegacyDimensionType1152 type) {
            super(level, type);
        }
    }

    /** 1.15's {@code NetherDimension}. */
    public static class Nether extends View {
        public Nether(Level level, LegacyDimensionType1152 type) {
            super(level, type);
        }
    }

    /** 1.15's {@code end.TheEndDimension}. */
    public static class End extends View {
        public End(Level level, LegacyDimensionType1152 type) {
            super(level, type);
        }
    }
}
