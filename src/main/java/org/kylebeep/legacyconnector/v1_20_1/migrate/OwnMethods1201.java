package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import org.kylebeep.legacyconnector.util.Declared;

/**
 * One method a mod class declares itself, by name and signature. Reflection cannot answer that on a dedicated server for every class:
 * {@code getDeclaredMethod} makes the JVM load the types of all the methods of the class, and one method (or lambda) that names a client class makes the
 * dist cleaner refuse, whichever method was asked for. A method handle lookup resolves the asked method alone.
 */
public final class OwnMethods1201 {
    private OwnMethods1201() {
    }

    /**
     * The method {@code owner} itself declares with that name and these parameters, or null. {@code returns} is its return type, used only when the class
     * cannot be reflected; otherwise the return type is not compared, as with {@code getDeclaredMethod}.
     */
    @Nullable
    public static MethodHandle declared(Class<?> owner, String name, Class<?> returns, Class<?>... params) {
        try {
            Method m = Declared.method(owner, name, params);
            m.setAccessible(true);
            return MethodHandles.lookup().unreflect(m);
        } catch (NoSuchMethodException e) {
            return null;
        } catch (IllegalAccessException | RuntimeException | LinkageError e) {
            return resolved(owner, name, MethodType.methodType(returns, params));
        }
    }

    /** A method and the class that declares it. */
    public record Own(Class<?> owner, MethodHandle handle) {}

    /**
     * The nearest instance method of that name and these parameters, answering a {@code returns} (or something narrower), that {@code type} or one of its
     * super classes declares; the walk ends at the first class {@code within} refuses. Null when none does. A call of the handle is virtual.
     */
    @Nullable
    public static Own nearest(Class<?> type, Predicate<Class<?>> within, String name, Class<?> returns, Class<?>... params) {
        for (Class<?> c = type; c != null && c != Object.class && within.test(c); c = c.getSuperclass()) {
            MethodHandle m = declared(c, name, returns, params);
            // a static method has no receiver
            if (m != null && m.type().parameterCount() == params.length + 1 && returns.isAssignableFrom(m.type().returnType())) return new Own(c, m);
        }
        return null;
    }

    /** The classes below the game's own ({@link #nearest}). */
    public static boolean belowTheGame(Class<?> c) {
        return !c.getName().startsWith("net.minecraft.");
    }

    /** The virtual method of exactly that type {@code owner} itself declares, or null; no other method of the class is looked at. */
    @Nullable
    public static MethodHandle resolved(Class<?> owner, String name, MethodType type) {
        return org.kylebeep.legacyconnector.util.OwnMethods.resolved(owner, name, type);
    }

    /** Calls the method on the receiver; what it throws comes through unchanged (a checked exception as the cause of an IllegalStateException). */
    public static Object invoke(MethodHandle method, Object receiver, Object... args) {
        return org.kylebeep.legacyconnector.util.OwnMethods.invoke(method, receiver, args);
    }
}
