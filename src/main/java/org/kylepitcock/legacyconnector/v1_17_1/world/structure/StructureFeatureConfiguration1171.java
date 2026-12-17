package org.kylepitcock.legacyconnector.v1_17_1.world.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** 1.17.1's {@code StructureFeatureConfiguration}: the placement grid of a structure (spacing and separation in chunks, and the salt of its random). */
public class StructureFeatureConfiguration1171 {
    public static final Codec<StructureFeatureConfiguration1171> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, 4096).fieldOf("spacing").forGetter(StructureFeatureConfiguration1171::spacing),
            Codec.intRange(0, 4096).fieldOf("separation").forGetter(StructureFeatureConfiguration1171::separation),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("salt").forGetter(StructureFeatureConfiguration1171::salt)
    ).apply(i, StructureFeatureConfiguration1171::new));

    private final int spacing;
    private final int separation;
    private final int salt;

    public StructureFeatureConfiguration1171(int spacing, int separation, int salt) {
        this.spacing = spacing;
        this.separation = separation;
        this.salt = salt;
    }

    public int spacing() {
        return spacing;
    }

    public int separation() {
        return separation;
    }

    public int salt() {
        return salt;
    }
}
