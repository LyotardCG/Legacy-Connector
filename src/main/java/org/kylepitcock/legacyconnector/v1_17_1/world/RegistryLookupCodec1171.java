package org.kylepitcock.legacyconnector.v1_17_1.world;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.stream.Stream;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/**
 * 1.16/1.17's {@code RegistryLookupCodec} (1.18 replaced it with {@code RegistryOps.retrieveRegistry}, 1.19.3 with holder getters): a map codec that
 * writes nothing and reads the registry of the running game (chunk generators kept their biome registry this way). The registry comes from the running
 * server, else from the static registries.
 */
public final class RegistryLookupCodec1171<E> extends MapCodec<Registry<E>> {
    private final ResourceKey<? extends Registry<E>> key;

    private RegistryLookupCodec1171(ResourceKey<? extends Registry<E>> key) {
        this.key = key;
    }

    public static <E> RegistryLookupCodec1171<E> create(ResourceKey<? extends Registry<E>> key) {
        return new RegistryLookupCodec1171<>(key);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> DataResult<Registry<E>> decode(DynamicOps<T> ops, MapLike<T> input) {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        Registry<E> r = server != null ? server.registryAccess().registry(key).orElse(null) : null;
        if (r == null) r = (Registry<E>) net.minecraft.core.registries.BuiltInRegistries.REGISTRY.get(((ResourceKey) key).location());
        return r != null ? DataResult.success(r) : DataResult.error(() -> "Legacy Connector: no registry " + key.location() + " to read yet");
    }

    @Override
    public <T> RecordBuilder<T> encode(Registry<E> input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
        return prefix;
    }

    @Override
    public <T> Stream<T> keys(DynamicOps<T> ops) {
        return Stream.empty();
    }

    @Override
    public String toString() {
        return "RegistryLookupCodec[" + key + "]";
    }
}
