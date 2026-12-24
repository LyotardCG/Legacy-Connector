package org.kylepitcock.legacyconnector.v1_16_5.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Forward stage A1: 1.16's {@code Biome.ClimateParameters} (MCP {@code Biome.Attributes}), the point of a biome in 1.16's multi-noise placement
 * (temperature, humidity, altitude, weirdness and an offset that pushes it away). 1.18 replaced it by {@code Climate.ParameterPoint}; a 1.16 mod uses
 * it in its own biome source (the closest point by {@link #fitness} wins) and in its data, so the class keeps 1.16's fields, codec and distance.
 */
public final class ClimateParameters1165 {
    public static final Codec<ClimateParameters1165> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.floatRange(-2.0F, 2.0F).fieldOf("temperature").forGetter(p -> p.temperature),
            Codec.floatRange(-2.0F, 2.0F).fieldOf("humidity").forGetter(p -> p.humidity),
            Codec.floatRange(-2.0F, 2.0F).fieldOf("altitude").forGetter(p -> p.altitude),
            Codec.floatRange(-2.0F, 2.0F).fieldOf("weirdness").forGetter(p -> p.weirdness),
            Codec.floatRange(0.0F, 1.0F).fieldOf("offset").forGetter(p -> p.offset)).apply(i, ClimateParameters1165::new));

    public final float temperature;
    public final float humidity;
    public final float altitude;
    public final float weirdness;
    public final float offset;

    public ClimateParameters1165(float temperature, float humidity, float altitude, float weirdness, float offset) {
        this.temperature = temperature;
        this.humidity = humidity;
        this.altitude = altitude;
        this.weirdness = weirdness;
        this.offset = offset;
    }

    /** 1.16 {@code fitness(other)}: the squared distance of the four climate values plus the squared difference of the offsets. */
    public float fitness(ClimateParameters1165 other) {
        return (this.temperature - other.temperature) * (this.temperature - other.temperature)
                + (this.humidity - other.humidity) * (this.humidity - other.humidity)
                + (this.altitude - other.altitude) * (this.altitude - other.altitude)
                + (this.weirdness - other.weirdness) * (this.weirdness - other.weirdness)
                + (this.offset - other.offset) * (this.offset - other.offset);
    }

    /** 1.16's equality: the four climate values (not the offset), as 1.16 compared them. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClimateParameters1165 p)) return false;
        return Float.compare(p.temperature, temperature) == 0 && Float.compare(p.humidity, humidity) == 0 && Float.compare(p.altitude, altitude) == 0
                && Float.compare(p.weirdness, weirdness) == 0;
    }

    @Override
    public int hashCode() {
        int h = temperature != 0.0F ? Float.floatToIntBits(temperature) : 0;
        h = 31 * h + (humidity != 0.0F ? Float.floatToIntBits(humidity) : 0);
        h = 31 * h + (altitude != 0.0F ? Float.floatToIntBits(altitude) : 0);
        return 31 * h + (weirdness != 0.0F ? Float.floatToIntBits(weirdness) : 0);
    }
}
