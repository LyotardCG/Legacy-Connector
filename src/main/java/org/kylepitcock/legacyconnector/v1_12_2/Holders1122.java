package org.kylepitcock.legacyconnector.v1_12_2;

import java.lang.reflect.Field;

/** Pieces of the 1.12.2 object holder injection ({@code Platform1122.injectObjectHolders}) that need no game. */
public final class Holders1122 {
    private Holders1122() {}

    /**
     * Why a holder found its name but stays unset (as Forge 1.12 left it): the registered object is not of the field's type. Other class names
     * tell another object under the name (an earlier registration kept); equal names with different loaders tell the field's class and the
     * object's class are two copies of one class.
     */
    public static String describeMismatch(Field f, String name, Object value) {
        Class<?> want = f.getType(), got = value.getClass();
        String why = want.getName().equals(got.getName())
                ? "the same class from two class loaders (" + got.getClassLoader() + " vs " + want.getClassLoader() + ")"
                : "another object under the name";
        return "Object holder " + f.getDeclaringClass().getName() + "." + f.getName() + " (" + name + ") stays unset: the registry holds a "
                + got.getName() + " there, the field wants a " + want.getName() + "; " + why;
    }

    /**
     * The add-on's hybrid object a registry entry stands for, when it is of the holder's {@code type} (a 1.12.2 block extending another
     * version's: the 1.12 registry holds its 1.12.2 view, the add-on's field takes the block itself), else null.
     */
    public static Object hybridOf(Object found, Class<?> type) {
        return found instanceof org.kylepitcock.legacyconnector.core.crossversion.Hybrid.View view && type.isInstance(view.mcc$hybrid())
                ? view.mcc$hybrid() : null;
    }
}
