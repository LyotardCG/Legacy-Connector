package org.kylebeep.legacyconnector.v1_20_1.migrate;

/** Enum constants a mod's mixin adds to a class of the game (the loader's constructor invokers call it, inside the enum's static initializer). */
public final class EnumConstants1201 {
    private EnumConstants1201() {}

    /**
     * The name for a new constant of {@code type}: the mod's, or with the ordinal behind it when the game has a constant of that name since. The mod's
     * constant stays in the list (its ordinals count on), but {@code valueOf(name)}, which answers the last one of a name, keeps answering the game's.
     */
    public static String free(Class<?> type, String name, int ordinal) {
        try {
            return type.getDeclaredField(name).isEnumConstant() ? name + "$" + ordinal : name;
        } catch (NoSuchFieldException e) {
            return name;
        }
    }
}
