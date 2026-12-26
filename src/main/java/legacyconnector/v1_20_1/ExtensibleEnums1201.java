package legacyconnector.v1_20_1;

import org.kylebeep.legacyconnector.core.LegacyEnums;

/**
 * The body the loader ({@code ExtensibleEnumCreate1201}) gives the {@code create(name, args...)} method of a mod's own Forge
 * {@code IExtensibleEnum}: what Forge's launch-time enum extender did. The constant is built with the enum's
 * {@code (String, int, args...)} constructor, appended to {@code $VALUES}, and the JDK's enum constant caches of the class are dropped
 * so {@code valueOf}, {@code EnumMap} and {@code EnumSet} see it ({@link LegacyEnums#create}). A name the enum already has, in any
 * case, returns that constant, as Forge's extender did. A constant that cannot be built fails as on Forge, with an exception, never a null constant.
 */
public final class ExtensibleEnums1201 {
    private ExtensibleEnums1201() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Enum create(Class enumType, String name, Class[] types, Object[] values) {
        Enum constant = (Enum) LegacyEnums.create(enumType, name, types, values);
        if (constant == null) throw new IllegalStateException("Could not add " + name + " to " + enumType.getName() + " (see the log for the cause)");
        return constant;
    }
}
