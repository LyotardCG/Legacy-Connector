package legacyconnector.v1_12_2.net.minecraftforge.common.config;

/** Forge's accessor for one {@code @Config} field: the config keys it stands for and their values, read and written in the field itself. */
public interface IFieldWrapper {
    /** The adapter for the field's value type (for a map: the type of its values). */
    ITypeAdapter getTypeAdapter();

    /** The qualified keys ({@code category.name}): one for a simple field, one per entry for a map. */
    String[] getKeys();

    Object getValue(String key);

    void setValue(String key, Object value);

    /** Whether the field holds a value for that key now. */
    boolean hasKey(String key);

    /** Whether the key belongs to this field (a map takes new entries under its own category). */
    boolean handlesKey(String key);

    /** Puts the comment, language key, restart flags and limits on the field's property or category. */
    @Deprecated
    void setupConfiguration(Configuration cfg, String desc, String langKey, boolean requiresMcRestart, boolean requiresWorldRestart);

    default void setupConfiguration(Configuration cfg, String desc, String langKey, boolean requiresMcRestart, boolean requiresWorldRestart, boolean hasSlidingControl) {
        setupConfiguration(cfg, desc, langKey, requiresMcRestart, requiresWorldRestart);
    }

    String getCategory();
}
