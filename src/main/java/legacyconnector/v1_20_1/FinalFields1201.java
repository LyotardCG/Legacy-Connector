package legacyconnector.v1_20_1;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * Java 8's way of writing a static final field, which Forge 36 mods (Java 8 mods) used: {@code Field m = Field.class.getDeclaredField("modifiers");
 * m.setInt(f, f.getModifiers() & ~Modifier.FINAL); f.set(null, value)}. Java 12 hides {@code Field.modifiers} and Java 18 refuses reflective writes
 * of static finals altogether. Mod code reaches this through {@link Early1201}: the lookup answers a placeholder field, writing it marks that
 * {@code Field} object as no longer final, and a write the JVM refuses to such a field goes through {@code Unsafe}, as it went through on Java 8. A
 * static final the mod did not mark stays refused, as it was. Names no game class (it runs while Mixin prepares).
 */
@SuppressWarnings({"deprecation", "removal"})
public final class FinalFields1201 {
    /** What {@code Field.class.getDeclaredField("modifiers")} answers in mod code. */
    @SuppressWarnings("unused")
    private static int modifiers;
    static final Field MODIFIERS;
    private static final sun.misc.Unsafe UNSAFE;
    /** The {@code Field} objects a mod cleared the final bit of (only those objects, as Java 8 changed only the one it was given). */
    private static final List<WeakReference<Field>> UNFINALIZED = new ArrayList<>();

    static {
        try {
            MODIFIERS = FinalFields1201.class.getDeclaredField("modifiers");
            Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            UNSAFE = (sun.misc.Unsafe) f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private FinalFields1201() {}

    static boolean isModifiers(Field field) {
        return field != null && field.equals(MODIFIERS);
    }

    /** {@code modifiersField.setInt(f, value)}: the final bit of that {@code Field} object. */
    static void setModifiers(Object target, int value) {
        if (!(target instanceof Field f)) return;
        synchronized (UNFINALIZED) {
            // by identity: Field.equals compares the member, and the same member reached through another lookup stays final, as on Java 8
            UNFINALIZED.removeIf(r -> r.get() == null || r.get() == f);
            if ((value & Modifier.FINAL) == 0) UNFINALIZED.add(new WeakReference<>(f));
        }
    }

    /** {@code modifiersField.getInt(f)}: the modifiers as the mod left them. */
    static int getModifiers(Object target) {
        if (!(target instanceof Field f)) return 0;
        return unfinalized(f) ? f.getModifiers() & ~Modifier.FINAL : f.getModifiers();
    }

    private static boolean unfinalized(Field f) {
        synchronized (UNFINALIZED) {
            for (WeakReference<Field> r : UNFINALIZED) {
                if (r.get() == f) return true;
            }
        }
        return false;
    }

    /**
     * A write the JVM refused: done through {@code Unsafe} when the mod cleared the field's final bit and the value fits the field (a raw write of a
     * wrong type would break the heap). Whether it was done.
     */
    static boolean put(Field field, Object target, Object value) {
        if (!Modifier.isFinal(field.getModifiers()) || !unfinalized(field)) return false;
        Class<?> t = field.getType();
        boolean isStatic = Modifier.isStatic(field.getModifiers());
        if (!isStatic && !field.getDeclaringClass().isInstance(target)) return false;
        if (t.isPrimitive() ? value == null : value != null && !t.isInstance(value)) return false;
        if (isStatic) UNSAFE.ensureClassInitialized(field.getDeclaringClass());
        Object base = isStatic ? UNSAFE.staticFieldBase(field) : target;
        long offset = isStatic ? UNSAFE.staticFieldOffset(field) : UNSAFE.objectFieldOffset(field);
        if (t == int.class) UNSAFE.putIntVolatile(base, offset, ((Number) value).intValue());
        else if (t == long.class) UNSAFE.putLongVolatile(base, offset, ((Number) value).longValue());
        else if (t == boolean.class) UNSAFE.putBooleanVolatile(base, offset, (Boolean) value);
        else if (t == float.class) UNSAFE.putFloatVolatile(base, offset, ((Number) value).floatValue());
        else if (t == double.class) UNSAFE.putDoubleVolatile(base, offset, ((Number) value).doubleValue());
        else if (t == short.class) UNSAFE.putShortVolatile(base, offset, ((Number) value).shortValue());
        else if (t == byte.class) UNSAFE.putByteVolatile(base, offset, ((Number) value).byteValue());
        else if (t == char.class) UNSAFE.putCharVolatile(base, offset, (Character) value);
        else UNSAFE.putObjectVolatile(base, offset, value);
        return true;
    }
}
