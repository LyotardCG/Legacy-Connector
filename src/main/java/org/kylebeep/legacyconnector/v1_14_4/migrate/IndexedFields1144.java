package org.kylebeep.legacyconnector.v1_14_4.migrate;

import java.lang.reflect.Field;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OldFieldOrder1201;

/**
 * Forge 28's {@code ObfuscationReflectionHelper.getPrivateValue(class, instance, index)} and {@code setPrivateValue(class, instance, value, index)}: the
 * field is the index-th the class declares; for a class of the game, the index-th the calling mod's version declared ({@link OldFieldOrder1201}).
 */
public final class IndexedFields1144 {
    private IndexedFields1144() {}

    private static Field field(Class<?> owner, int index) {
        Field field = OldFieldOrder1201.at(owner, index);
        field.setAccessible(true);
        return field;
    }

    public static Object getPrivateValue(Class<?> owner, Object instance, int index) {
        try {
            return legacyconnector.v1_20_1.Early1201.fieldGet(field(owner, index), instance);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void setPrivateValue(Class<?> owner, Object instance, Object value, int index) {
        try {
            legacyconnector.v1_20_1.Early1201.fieldSet(field(owner, index), instance, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
