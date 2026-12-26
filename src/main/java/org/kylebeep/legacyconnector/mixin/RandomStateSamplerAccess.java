package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The climate a level's biomes are read with, replaced for a 1.18.2 generator that has its own. */
@Mixin(RandomState.class)
public interface RandomStateSamplerAccess {
    @Mutable
    @Final
    @Accessor("sampler")
    void legacyconnector$setSampler(Climate.Sampler sampler);
}
