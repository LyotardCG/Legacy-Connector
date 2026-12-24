package org.kylepitcock.legacyconnector.v1_17_1.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

/**
 * 1.17's {@code ConfiguredDecorator}: where a feature goes, as the 1.21.1 placement modifiers that do the same, in order (the first one's positions feed the
 * next). 1.17 nested one decorator in another ({@code a.decorated(b)}: b's positions, then a's at each of them); here that is one list, b's steps first.
 * One made from a decorator and its configuration ({@code new ConfiguredDecorator(decorator, config)}, {@code decorator.configured(config)}) keeps both,
 * so a mod reads {@code config()} back and asks {@code getPositions} as 1.16/1.17 did.
 */
public final class ConfiguredDecorator1171 implements Decoratable1171<ConfiguredDecorator1171> {
    private static final Codec<ConfiguredDecorator1171> LIST = PlacementModifier.CODEC.listOf().xmap(ConfiguredDecorator1171::new, ConfiguredDecorator1171::modifiers);

    /**
     * 1.16/1.17's codec of a configured decorator: here the list of its placement modifiers (1.18's form of the same placement), written as that list.
     * A decorator in 1.16/1.17's own form ({@code {"type": ..., "config": ...}}, from a mod's data or code) is read through the loader's converter of
     * 1.16 decorators into the same list.
     */
    public static final Codec<ConfiguredDecorator1171> CODEC = new Codec<>() {
        @Override
        public <T> com.mojang.serialization.DataResult<com.mojang.datafixers.util.Pair<ConfiguredDecorator1171, T>> decode(
                com.mojang.serialization.DynamicOps<T> ops, T input) {
            com.mojang.serialization.DynamicOps<T> registryOps = withRegistries(ops);
            com.mojang.serialization.DataResult<com.mojang.datafixers.util.Pair<ConfiguredDecorator1171, T>> list = LIST.decode(registryOps, input);
            if (list.result().isPresent()) return list;
            T converted = convertOld(ops, input);
            return converted == null ? list : LIST.decode(registryOps, converted);
        }

        @Override
        public <T> com.mojang.serialization.DataResult<T> encode(ConfiguredDecorator1171 input, com.mojang.serialization.DynamicOps<T> ops, T prefix) {
            com.mojang.serialization.DataResult<T> plain = LIST.encode(input, ops, prefix);
            return plain.result().isPresent() ? plain : LIST.encode(input, withRegistries(ops), prefix);
        }
    };

    private static volatile java.lang.invoke.MethodHandle convertOld;
    private static volatile boolean convertLooked;

    private static <T> com.mojang.serialization.DynamicOps<T> withRegistries(com.mojang.serialization.DynamicOps<T> ops) {
        if (ops instanceof net.minecraft.resources.RegistryOps<T>) return ops;
        net.minecraft.core.RegistryAccess access = org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192.worldAccess();
        return access == null ? ops : net.minecraft.resources.RegistryOps.create(ops, access);
    }

    /** The placement list of a 1.16/1.17-form configured decorator, else null. */
    private static <T> T convertOld(com.mojang.serialization.DynamicOps<T> ops, T input) {
        java.lang.invoke.MethodHandle h = convertHandle();
        if (h == null) return null;
        try {
            com.google.gson.JsonElement json = ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, input);
            if (!json.isJsonObject()) return null;
            String out = (String) h.invokeExact(json.toString());
            return out == null ? null : com.mojang.serialization.JsonOps.INSTANCE.convertTo(ops, com.google.gson.JsonParser.parseString(out));
        } catch (Throwable t) {
            return null;
        }
    }

    private static java.lang.invoke.MethodHandle convertHandle() {
        if (convertLooked) return convertOld;
        synchronized (ConfiguredDecorator1171.class) {
            if (!convertLooked) {
                try {
                    Class<?> c = Class.forName("org.kylepitcock.legacyconnector.loader.resource.DataConverter1201", true, ConfiguredDecorator1171.class.getClassLoader());
                    convertOld = java.lang.invoke.MethodHandles.publicLookup().findStatic(c, "configuredDecorator1165",
                            java.lang.invoke.MethodType.methodType(String.class, String.class));
                } catch (ReflectiveOperationException | LinkageError e) {
                    convertOld = null; // no loader: placement lists only
                }
                convertLooked = true;
            }
        }
        return convertOld;
    }

    private final List<PlacementModifier> modifiers;
    private final FeatureDecorator1171<?> decorator;
    private final DecoratorConfiguration1171 config;

    ConfiguredDecorator1171(List<PlacementModifier> modifiers) {
        this(modifiers, null, null);
    }

    private ConfiguredDecorator1171(List<PlacementModifier> modifiers, FeatureDecorator1171<?> decorator, DecoratorConfiguration1171 config) {
        this.modifiers = List.copyOf(modifiers);
        this.decorator = decorator;
        this.config = config;
    }

    /** 1.16/1.17's {@code new ConfiguredDecorator(decorator, config)}: as {@code decorator.configured(config)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public ConfiguredDecorator1171(FeatureDecorator1171 decorator, DecoratorConfiguration1171 config) {
        this(decorator.modifiers(config), decorator, config);
    }

    public static ConfiguredDecorator1171 of(PlacementModifier... modifiers) {
        return new ConfiguredDecorator1171(List.of(modifiers));
    }

    /** The placement modifiers, outermost first. */
    public List<PlacementModifier> modifiers() {
        return modifiers;
    }

    /** 1.16/1.17's {@code config()}: the configuration it was made with (null for a decorator made of others, which 1.17 nested as {@code DECORATED}). */
    public DecoratorConfiguration1171 config() {
        return config;
    }

    /** The decorator it was made with (null as for {@link #config()}). */
    public FeatureDecorator1171<?> decorator() {
        return decorator;
    }

    /**
     * 1.16/1.17's {@code getPositions(context, random, pos)}: the decorator's positions; a decorator made of others places through each of its steps in
     * turn (the positions of one feed the next), as 1.17's {@code DECORATED} did.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Stream<BlockPos> getPositions(DecorationContext1171 context, Random random, BlockPos pos) {
        if (decorator != null && decorator.configCodec() != null) return ((FeatureDecorator1171) decorator).getPositions(context, random, config, pos);
        net.minecraft.util.RandomSource source = org.kylepitcock.legacyconnector.v1_18_2.migrate.Random1182.source(random);
        Stream<BlockPos> positions = Stream.of(pos);
        for (PlacementModifier step : modifiers) {
            positions = positions.flatMap(p -> step.getPositions(context.placementContext(), source, p));
        }
        return positions;
    }

    @Override
    public ConfiguredDecorator1171 decorated(ConfiguredDecorator1171 outer) {
        List<PlacementModifier> all = new ArrayList<>(outer.modifiers);
        all.addAll(modifiers);
        return new ConfiguredDecorator1171(all);
    }

    @Override
    public String toString() {
        return "ConfiguredDecorator1171" + modifiers;
    }
}
