package org.kylebeep.legacyconnector;

import sun.misc.Unsafe;

/** Objects made without their constructors (entities need a level), with the fields a test needs set by name. */
public final class Allocated {
    private Allocated() {}

    @SuppressWarnings("unchecked")
    public static <T> T of(Class<T> type) throws ReflectiveOperationException {
        var f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        try {
            return (T) ((Unsafe) f.get(null)).allocateInstance(type);
        } catch (InstantiationException e) {
            throw new AssertionError(e);
        }
    }

    public static void set(Object object, Class<?> owner, String field, Object value) throws ReflectiveOperationException {
        var f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Unsafe unsafe = (Unsafe) f.get(null);
        unsafe.putObject(object, unsafe.objectFieldOffset(owner.getDeclaredField(field)), value);
    }

    /** A modern entity standing at the block whose legacy view is {@code legacy}, whichever version that is. */
    public static net.minecraft.world.entity.Entity standingFor(Object legacy, net.minecraft.core.BlockPos at) throws ReflectiveOperationException {
        var part = of(org.kylebeep.legacyconnector.core.host.LegacyPartEntity.class);
        var face = (org.kylebeep.legacyconnector.core.host.LegacyPartEntity.Face) java.lang.reflect.Proxy.newProxyInstance(Allocated.class.getClassLoader(),
                new Class<?>[] {org.kylebeep.legacyconnector.core.host.LegacyPartEntity.Face.class}, (p, m, a) -> m.getName().equals("legacy") ? legacy : null);
        set(part, org.kylebeep.legacyconnector.core.host.LegacyPartEntity.class, "face", face);
        set(part, net.minecraft.world.entity.Entity.class, "blockPosition", at);
        return part;
    }

    /** Gives {@code to} the value {@code from} has in the field, final or not. */
    public static void copy(Object from, Object to, java.lang.reflect.Field field) throws ReflectiveOperationException {
        var f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Unsafe unsafe = (Unsafe) f.get(null);
        long at = unsafe.objectFieldOffset(field);
        Class<?> t = field.getType();
        if (!t.isPrimitive()) unsafe.putObject(to, at, unsafe.getObject(from, at));
        else if (t == boolean.class) unsafe.putBoolean(to, at, unsafe.getBoolean(from, at));
        else if (t == byte.class) unsafe.putByte(to, at, unsafe.getByte(from, at));
        else if (t == short.class) unsafe.putShort(to, at, unsafe.getShort(from, at));
        else if (t == char.class) unsafe.putChar(to, at, unsafe.getChar(from, at));
        else if (t == int.class) unsafe.putInt(to, at, unsafe.getInt(from, at));
        else if (t == long.class) unsafe.putLong(to, at, unsafe.getLong(from, at));
        else if (t == float.class) unsafe.putFloat(to, at, unsafe.getFloat(from, at));
        else unsafe.putDouble(to, at, unsafe.getDouble(from, at));
    }
}
