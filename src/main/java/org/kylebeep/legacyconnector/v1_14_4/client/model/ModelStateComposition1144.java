package org.kylebeep.legacyconnector.v1_14_4.client.model;

import java.util.Optional;

/** Forge 28's {@code ModelStateComposition}: for each part the first state's transformation applied after the second's. */
public class ModelStateComposition1144 implements IModelState1144, HostState1144 {
    private final IModelState1144 first;
    private final IModelState1144 second;
    private final boolean uvLock;

    public ModelStateComposition1144(IModelState1144 first, IModelState1144 second) {
        this(first, second, false);
    }

    public ModelStateComposition1144(IModelState1144 first, IModelState1144 second, boolean uvLock) {
        this.first = first;
        this.second = second;
        this.uvLock = uvLock;
    }

    @Override
    public boolean isUvLocked() {
        return uvLock;
    }

    @Override
    public IModelState1144 getState() {
        return this;
    }

    @Override
    public Optional<TRSRTransformation1144> apply(Optional<? extends IModelPart1144> part) {
        Optional<TRSRTransformation1144> f = States1144.apply(first, part), s = States1144.apply(second, part);
        if (f.isPresent() && s.isPresent()) return Optional.of(f.get().compose(s.get()));
        return f.isPresent() ? f : s;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof ModelStateComposition1144 c && getClass() == c.getClass() && java.util.Objects.equals(first, c.first)
                && java.util.Objects.equals(second, c.second);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(first, second);
    }
}
