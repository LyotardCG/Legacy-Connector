package org.kylebeep.legacyconnector.v1_14_4.client.model;

import com.google.common.collect.ImmutableMap;
import java.util.Optional;

/** Forge 28's {@code SimpleModelState}: one transformation per part, and one for the whole model. */
public final class SimpleModelState1144 implements IModelState1144, HostState1144 {
    private final ImmutableMap<?, TRSRTransformation1144> map;
    private final Optional<TRSRTransformation1144> base;

    public SimpleModelState1144(ImmutableMap<?, TRSRTransformation1144> map) {
        this(map, Optional.empty());
    }

    public SimpleModelState1144(ImmutableMap<?, TRSRTransformation1144> map, Optional<TRSRTransformation1144> base) {
        this.map = map;
        this.base = base;
    }

    @Override
    public IModelState1144 getState() {
        return this;
    }

    @Override
    public Optional<TRSRTransformation1144> apply(Optional<? extends IModelPart1144> part) {
        if (part.isEmpty()) return base;
        // an Object: the part is a display context, which is no IModelPart1144
        Object key = ((Optional<?>) part).get();
        return Optional.ofNullable(map.get(key));
    }
}
