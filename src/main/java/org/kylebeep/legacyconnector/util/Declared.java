package org.kylebeep.legacyconnector.util;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.Supplier;
import org.spongepowered.asm.mixin.throwables.MixinError;

/**
 * Reflection on a class of any mod. Every question here makes the JVM load the types that all methods (or fields, or constructors) of the class name, and one
 * of them may not load: a class of an absent mod is a {@link LinkageError}, which the callers handle. On a dedicated server a type can also be a screen that a
 * mixin of another mod targets: Mixin gives up on it with a {@link MixinError}, which extends {@link Error} directly, so it passed every such handler and
 * stopped the server. These methods answer the same as those of {@link Class}, but throw a {@link NoClassDefFoundError} (cause: Mixin's error) for it.
 * Every other error (out of memory, stack overflow, thread death) comes through as it is.
 */
public final class Declared {
    private Declared() {
    }

    /** {@link Class#getDeclaredMethods()}. */
    public static Method[] methods(Class<?> owner) {
        return ask(owner, owner::getDeclaredMethods);
    }

    /** {@link Class#getDeclaredMethod}. */
    public static Method method(Class<?> owner, String name, Class<?>... params) throws NoSuchMethodException {
        try {
            return owner.getDeclaredMethod(name, params);
        } catch (MixinError e) {
            throw unloadable(owner, e);
        }
    }

    /** {@link Class#getMethods()}. */
    public static Method[] publicMethods(Class<?> owner) {
        return ask(owner, owner::getMethods);
    }

    /** {@link Class#getMethod}. */
    public static Method publicMethod(Class<?> owner, String name, Class<?>... params) throws NoSuchMethodException {
        try {
            return owner.getMethod(name, params);
        } catch (MixinError e) {
            throw unloadable(owner, e);
        }
    }

    /** {@link Class#getDeclaredConstructors()}. */
    public static Constructor<?>[] constructors(Class<?> owner) {
        return ask(owner, owner::getDeclaredConstructors);
    }

    /** {@link Class#getDeclaredConstructor}. */
    public static <T> Constructor<T> constructor(Class<T> owner, Class<?>... params) throws NoSuchMethodException {
        try {
            return owner.getDeclaredConstructor(params);
        } catch (MixinError e) {
            throw unloadable(owner, e);
        }
    }

    /** {@link Class#getConstructors()}. */
    public static Constructor<?>[] publicConstructors(Class<?> owner) {
        return ask(owner, owner::getConstructors);
    }

    /** {@link Class#getConstructor}. */
    public static <T> Constructor<T> publicConstructor(Class<T> owner, Class<?>... params) throws NoSuchMethodException {
        try {
            return owner.getConstructor(params);
        } catch (MixinError e) {
            throw unloadable(owner, e);
        }
    }

    /** {@link Class#getDeclaredField}. */
    public static Field field(Class<?> owner, String name) throws NoSuchFieldException {
        try {
            return owner.getDeclaredField(name);
        } catch (MixinError e) {
            throw unloadable(owner, e);
        }
    }

    /** {@link Class#getDeclaredFields()}. */
    public static Field[] fields(Class<?> owner) {
        return ask(owner, owner::getDeclaredFields);
    }

    /** {@link Class#getFields()}. */
    public static Field[] publicFields(Class<?> owner) {
        return ask(owner, owner::getFields);
    }

    private static <T> T ask(Class<?> owner, Supplier<T> question) {
        try {
            return question.get();
        } catch (MixinError e) {
            throw unloadable(owner, e);
        }
    }

    private static NoClassDefFoundError unloadable(Class<?> owner, MixinError e) {
        NoClassDefFoundError answer = new NoClassDefFoundError("a type " + owner.getName() + " names could not be loaded: " + e);
        answer.initCause(e);
        return answer;
    }

    /** The public method without parameters, made accessible, or null. */
    public static Method openMethod(Class<?> type, String name) {
        try {
            Method m = publicMethod(type, name);
            m.setAccessible(true);
            return m;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** The declared field, made accessible, or null. */
    public static Field openField(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** The class a primitive type is boxed in; any other class itself. */
    public static Class<?> boxed(Class<?> c) {
        if (!c.isPrimitive()) return c;
        if (c == int.class) return Integer.class;
        if (c == boolean.class) return Boolean.class;
        if (c == float.class) return Float.class;
        if (c == double.class) return Double.class;
        if (c == long.class) return Long.class;
        if (c == short.class) return Short.class;
        if (c == byte.class) return Byte.class;
        return Character.class;
    }
}
