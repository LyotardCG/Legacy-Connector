package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.mojang.serialization.Codec;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import org.kylepitcock.legacyconnector.v1_16_5.world.Registries1165;
import org.kylepitcock.legacyconnector.v1_16_5.world.SurfaceBuilders1165;
import org.kylepitcock.legacyconnector.v1_17_1.world.Features1171;

/**
 * 1.16's {@code Registry} members the layer's world generation registries answer:
 * <ul>
 * <li>{@code registry.dispatch(typeOf, codecOf)}: a 1.16 registry was its own codec (by name); 1.17 made that {@code byNameCodec()}. The codec that
 * writes a value's type from the registry under {@code "type"} and the value with the type's codec.</li>
 * <li>{@code Registry.DECORATOR}: the placement decorators, the layer's registry of them ({@link Features1171#decorators()}, where Forge's
 * {@code DECORATORS} already leads).</li>
 * <li>{@code SURFACE_BUILDER_REGISTRY}, {@code CONFIGURED_SURFACE_BUILDER_REGISTRY}: the keys of the layer's surface builder registries
 * ({@link SurfaceBuilders1165}, {@link Registries1165}).</li>
 * </ul>
 */
public final class RegistryCodecs1165 {
    private RegistryCodecs1165() {}

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Codec dispatch(Registry registry, Function typeOf, Function codecOf) {
        return registry.byNameCodec().dispatch(typeOf, codecOf);
    }

    /**
     * A 1.16 registry where the mod's code holds it as a codec ({@code Codec<Block> BLOCK = Registry.BLOCK;}, an argument or a return typed
     * {@code Codec}): 1.16's {@code Registry} implemented {@code Codec} by name, 1.21.1's gives that codec through {@code byNameCodec()}
     * ({@code RegistryCodec1165Pass} puts this call where the value becomes a codec). A null stays null.
     */
    @SuppressWarnings("rawtypes")
    public static Codec codec(Registry registry) {
        return registry == null ? null : registry.byNameCodec();
    }

    @SuppressWarnings("rawtypes")
    public static Registry decorators() {
        return ((legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistryWrapper) Features1171.decorators()).mcc$registry();
    }

    public static ResourceKey<?> surfaceBuilderKey() {
        return SurfaceBuilders1165.KEY;
    }

    public static ResourceKey<?> configuredSurfaceBuilderKey() {
        return Registries1165.CONFIGURED_SURFACE_BUILDER_KEY;
    }
}
