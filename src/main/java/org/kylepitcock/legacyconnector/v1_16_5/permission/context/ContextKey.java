package org.kylepitcock.legacyconnector.v1_16_5.permission.context;

/** Forge 36's typed key of a permission context value. */
public final class ContextKey<T> {
    private final String id;
    private final Class<T> typeClass;

    private ContextKey(String id, Class<T> c) {
        this.id = id;
        this.typeClass = c;
    }

    public static <E> ContextKey<E> create(String id, Class<E> c) {
        if (id == null || id.isEmpty()) throw new IllegalArgumentException("ID can't be blank!");
        return new ContextKey<>(id, c);
    }

    @Override
    public String toString() {
        return "ContextKey:" + id;
    }

    @Override
    public boolean equals(Object o) {
        return o == this || o instanceof ContextKey<?> k && id.equals(k.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    public String name() {
        return id;
    }

    public Class<T> getType() {
        return typeClass;
    }
}
