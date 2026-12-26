package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.ColorResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Legacy 1.14 mods replace the biome colour functions (a season mod's tints): the fields were not final then. */
@Mixin(BiomeColors.class)
public interface BiomeColorsAccess1144 {
    @Mutable
    @Accessor("GRASS_COLOR_RESOLVER")
    static void legacyconnector$setGrass(ColorResolver resolver) {
        throw new AssertionError();
    }

    @Mutable
    @Accessor("FOLIAGE_COLOR_RESOLVER")
    static void legacyconnector$setFoliage(ColorResolver resolver) {
        throw new AssertionError();
    }

    @Mutable
    @Accessor("WATER_COLOR_RESOLVER")
    static void legacyconnector$setWater(ColorResolver resolver) {
        throw new AssertionError();
    }
}
