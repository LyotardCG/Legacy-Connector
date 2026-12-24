package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;

/**
 * 1.18.2 / 1.19.2's {@code MultiNoiseBiomeSource.PresetInstance} (forward stage C; the type is gone since 1.19.4): a preset with the biome registry it
 * is read over. Mods built one to hand to a multi-noise source's constructor ({@link MultiNoisePresets1192}).
 */
public final class PresetInstance1192 {
    private final MultiNoiseBiomeSourceParameterList.Preset preset;
    private final Registry<Biome> biomes;

    public PresetInstance1192(MultiNoiseBiomeSourceParameterList.Preset preset, Registry<Biome> biomes) {
        this.preset = preset;
        this.biomes = biomes;
    }

    public MultiNoiseBiomeSourceParameterList.Preset preset() {
        return preset;
    }

    public Registry<Biome> biomes() {
        return biomes;
    }

    /** The preset's parameter list over the instance's biomes. */
    public Climate.ParameterList<Holder<Biome>> parameters() {
        return MultiNoisePresets1192.parameters(preset, biomes);
    }

    /** {@code PresetInstance.biomeSource()}: a multi-noise source of the preset's list. */
    public MultiNoiseBiomeSource biomeSource() {
        return MultiNoiseBiomeSource.createFromList(parameters());
    }
}
