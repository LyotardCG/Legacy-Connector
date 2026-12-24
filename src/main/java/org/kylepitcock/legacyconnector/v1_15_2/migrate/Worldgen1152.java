package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import java.util.function.Function;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.DiskConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.EndGatewayConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.ProbabilityFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SpikeConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;

/**
 * Minecraft 1.15's world generation types were built from a deserializer ({@code Function<Dynamic<?>, FC>}, DataFixerUpper 2) where 1.16 takes a
 * {@link Codec}: {@code new Feature<>(NoneFeatureConfiguration::deserialize)}. The deserializer becomes a codec that reads through it (writing a 1.15
 * configuration back is not possible: 1.15 had no serializer for it; configured features in code are never written), and the configurations' static
 * {@code deserialize(Dynamic)} methods read through the 1.16+ codec of the same class.
 */
public final class Worldgen1152 {
    private Worldgen1152() {}

    /** A codec reading through a 1.15 deserializer. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Codec<?> codec(Function<?, ?> deserializer) {
        Function<Dynamic<?>, Object> read = (Function) deserializer;
        return Codec.PASSTHROUGH.flatXmap(dynamic -> {
            try {
                return DataResult.success(read.apply(dynamic));
            } catch (RuntimeException e) {
                return DataResult.error(() -> "1.15 deserializer failed: " + e);
            }
        }, value -> DataResult.error(() -> "a 1.15 world generation configuration cannot be written: " + value));
    }

    private static <T> T parse(Codec<T> codec, Dynamic<?> dynamic) {
        return codec.parse(dynamic).getOrThrow(IllegalArgumentException::new);
    }

    public static NoneFeatureConfiguration noneConfiguration(Dynamic<?> dynamic) {
        return NoneFeatureConfiguration.INSTANCE;
    }

    public static ProbabilityFeatureConfiguration probabilityConfiguration(Dynamic<?> dynamic) {
        return parse(ProbabilityFeatureConfiguration.CODEC, dynamic);
    }

    public static BlockStateConfiguration blockStateConfiguration(Dynamic<?> dynamic) {
        return parse(BlockStateConfiguration.CODEC, dynamic);
    }

    public static DiskConfiguration diskConfiguration(Dynamic<?> dynamic) {
        return parse(DiskConfiguration.CODEC, dynamic);
    }

    public static SpikeConfiguration spikeConfiguration(Dynamic<?> dynamic) {
        return parse(SpikeConfiguration.CODEC, dynamic);
    }

    public static EndGatewayConfiguration endGatewayConfiguration(Dynamic<?> dynamic) {
        return parse(EndGatewayConfiguration.CODEC, dynamic);
    }

    public static OreConfiguration oreConfiguration(Dynamic<?> dynamic) {
        return parse(OreConfiguration.CODEC, dynamic);
    }

    public static TreeConfiguration treeConfiguration(Dynamic<?> dynamic) {
        return parse(TreeConfiguration.CODEC, dynamic);
    }

    /** {@code BlockState.deserialize(dynamic)} (1.15 read a state as {Name, Properties}, as the codec does). */
    public static BlockState blockState(Dynamic<?> dynamic) {
        return parse(BlockState.CODEC, dynamic);
    }
}
