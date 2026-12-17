package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/**
 * A mod's own model data class ({@link LegacyModelData1182}) where 1.21.1 takes a {@code ModelData}: {@link #box} puts it inside one (under
 * {@link #LEGACY}), {@link #unbox} takes it out again where the mod casts or tests for its class, and the three methods of Forge 1.18.2's
 * {@code IModelData} answer for either kind. The loader calls these at the places it cannot type (returns, the last argument of a call, field
 * writes, casts and {@code instanceof} on the mod's classes, every {@code getData}/{@code hasProperty}/{@code setData}).
 */
public final class ModelDataBox1182 {
    /** The mod's own data inside a {@code ModelData}. */
    public static final ModelProperty<LegacyModelData1182> LEGACY = new ModelProperty<>();

    private ModelDataBox1182() {}

    /** Any model data as a {@code ModelData}. */
    public static ModelData box(Object data) {
        if (data == null || data instanceof ModelData) return (ModelData) data;
        if (data instanceof LegacyModelData1182 legacy) return ModelData.builder().with(LEGACY, legacy).build();
        throw new ClassCastException(data.getClass().getName() + " is not model data");
    }

    /** The mod's own data a {@code ModelData} carries, or the value itself. */
    public static Object unbox(Object data) {
        if (data instanceof ModelData md && md != ModelData.EMPTY) {
            LegacyModelData1182 legacy = md.get(LEGACY);
            if (legacy != null) return legacy;
        }
        return data;
    }

    /** {@code data.getData(property)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object get(Object data, ModelProperty property) {
        Object own = unbox(data);
        if (own instanceof LegacyModelData1182 legacy) return legacy.get(property);
        return data == null ? null : ((ModelData) data).get(property);
    }

    /** {@code data.hasProperty(property)}. */
    public static boolean has(Object data, ModelProperty<?> property) {
        Object own = unbox(data);
        if (own instanceof LegacyModelData1182 legacy) return legacy.has(property);
        return data != null && ((ModelData) data).has(property);
    }

    /** {@code data.setData(property, value)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object setData(Object data, ModelProperty property, Object value) {
        Object own = unbox(data);
        if (own instanceof LegacyModelData1182 legacy) return legacy.setData(property, value);
        return ModelData1182.setData((ModelData) data, property, value);
    }
}
