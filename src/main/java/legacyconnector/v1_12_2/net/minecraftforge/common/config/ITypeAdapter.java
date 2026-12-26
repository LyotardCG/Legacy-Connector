package legacyconnector.v1_12_2.net.minecraftforge.common.config;

/** Forge's per-type conversion between config properties and field values; mods use it by reflection and through {@link IFieldWrapper}. */
public interface ITypeAdapter {
    void setDefaultValue(Property property, Object value);

    void setValue(Property property, Object value);

    Object getValue(Property property);

    Property.Type getType();

    boolean isArrayAdapter();
}
