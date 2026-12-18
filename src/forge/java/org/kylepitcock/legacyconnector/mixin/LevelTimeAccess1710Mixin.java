package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelTimeAccess;
import org.kylepitcock.legacyconnector.v1_7_10.dimension.DimensionTime1710;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge 1.20.1 replacement of the upstream mixin (same name, see build.gradle): Mixin 0.8.5 cannot inject into the interface's default methods,
 * so {@link Level} overrides them with vanilla's body plus the legacy providers' time and moon phase.
 * shortcut: covers every Level (server and client); WorldGenRegion keeps vanilla's sky time. Add the same override there if a mod's generator reads it.
 */
@Mixin(Level.class)
public abstract class LevelTimeAccess1710Mixin implements LevelTimeAccess {
    @Override
    public float getTimeOfDay(float partialTick) {
        float current = dimensionType().timeOfDay(dayTime());
        float time = DimensionTime1710.timeOfDay(this, partialTick, current);
        return org.kylepitcock.legacyconnector.v1_12_2.dimension.DimensionTime1122.timeOfDay(this, partialTick, time);
    }

    @Override
    public int getMoonPhase() {
        int current = dimensionType().moonPhase(dayTime());
        int phase = DimensionTime1710.moonPhase(this, current);
        return org.kylepitcock.legacyconnector.v1_12_2.dimension.DimensionTime1122.moonPhase(this, phase);
    }
}
