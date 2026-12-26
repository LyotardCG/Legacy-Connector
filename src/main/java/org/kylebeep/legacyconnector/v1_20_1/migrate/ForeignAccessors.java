package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.CallSite;
import java.lang.invoke.ConstantCallSite;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import org.kylebeep.legacyconnector.util.Declared;

/**
 * A call through a mixin accessor or invoker interface of a mod that is not installed (the loader's {@code ForeignMixinRef1201} turns
 * {@code ((OtherModAccessor) object).getFoo()} into an {@code invokedynamic} bootstrapped here). Such an interface only names members the target class
 * already has, so the call is answered from the receiver itself: a method of the same name and parameters, the field an {@code @Accessor} name stands for
 * ({@code getFoo}/{@code isFoo} read {@code foo}, {@code setFoo} writes it) or the method an {@code @Invoker} name stands for ({@code callFoo},
 * {@code invokeFoo}). Resolved once per receiver class; when nothing matches, the call throws {@link NoClassDefFoundError} for the missing interface,
 * which is what the JVM did when the mod's code ran without the other mod.
 */
public final class ForeignAccessors {
    private ForeignAccessors() {
    }

    private static final MethodHandle DISPATCH;

    static {
        try {
            DISPATCH = MethodHandles.lookup().findStatic(ForeignAccessors.class, "dispatch", MethodType.methodType(Object.class, Site.class, Object[].class));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** Bootstrap: {@code type} is the receiver (as Object) followed by the interface method's parameters; {@code owner} the missing interface. */
    public static CallSite bootstrap(MethodHandles.Lookup lookup, String name, MethodType type, String owner) {
        Site site = new Site(owner, name, type.dropParameterTypes(0, 1));
        MethodHandle h = DISPATCH.bindTo(site).asCollector(Object[].class, type.parameterCount()).asType(type);
        return new ConstantCallSite(h);
    }

    private static Object dispatch(Site site, Object[] args) throws Throwable {
        Object receiver = args[0];
        if (receiver == null) throw new NullPointerException("receiver of " + site.owner.replace('/', '.') + "." + site.name);
        MethodHandle h = site.handles.get(receiver.getClass());
        if (h == null) throw new NoClassDefFoundError(site.owner);
        return h.invokeWithArguments(args);
    }

    /** What an accessor or invoker method named {@code name} with type {@code type} stands for on {@code target}; null when nothing fits. */
    static MethodHandle resolve(Class<?> target, String name, MethodType type) {
        Class<?>[] params = type.parameterArray();
        try {
            Method same = findMethod(target, name, params);
            if (same != null) return unreflect(same, type);
            String bare = stripPrefix(name, "call", "invoke");
            if (bare != null) {
                Method invoked = findMethod(target, bare, params);
                if (invoked != null) return unreflect(invoked, type);
            }
            String getter = stripPrefix(name, "get", "is");
            if (getter != null && params.length == 0 && type.returnType() != void.class) {
                Field f = findField(target, getter, type.returnType(), true);
                if (f != null) return MethodHandles.lookup().unreflectGetter(f);
            }
            String setter = stripPrefix(name, "set");
            if (setter != null && params.length == 1 && type.returnType() == void.class) {
                Field f = findField(target, setter, params[0], false);
                if (f != null) return MethodHandles.lookup().unreflectSetter(f);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
        return null;
    }

    private static MethodHandle unreflect(Method m, MethodType type) throws IllegalAccessException {
        if (!type.returnType().isAssignableFrom(m.getReturnType()) && type.returnType() != void.class) return null;
        return MethodHandles.lookup().unreflect(m);
    }

    private static Method findMethod(Class<?> target, String name, Class<?>[] params) {
        for (Class<?> c = target; c != null; c = c.getSuperclass()) {
            for (Method m : Declared.methods(c)) {
                if (m.getName().equals(name) && !Modifier.isStatic(m.getModifiers()) && Arrays.equals(m.getParameterTypes(), params)) {
                    m.setAccessible(true);
                    return m;
                }
            }
        }
        return null;
    }

    private static Field findField(Class<?> target, String name, Class<?> type, boolean reading) {
        for (Class<?> c = target; c != null; c = c.getSuperclass()) {
            for (Field f : Declared.fields(c)) {
                if (Modifier.isStatic(f.getModifiers()) || !f.getName().equals(name)) continue;
                if (reading ? !type.isAssignableFrom(f.getType()) && !(type.isPrimitive() && type == f.getType()) : f.getType() != type) continue;
                if (!reading && Modifier.isFinal(f.getModifiers())) continue;
                f.setAccessible(true);
                return f;
            }
        }
        return null;
    }

    /** "getFoo" -> "foo" for the given prefixes; null when the name has none of them. */
    private static String stripPrefix(String name, String... prefixes) {
        for (String p : prefixes) {
            if (name.length() > p.length() && name.startsWith(p) && Character.isUpperCase(name.charAt(p.length()))) {
                return Character.toLowerCase(name.charAt(p.length())) + name.substring(p.length() + 1);
            }
        }
        return null;
    }

    private static final class Site {
        final String owner;
        final String name;
        final ClassValue<MethodHandle> handles;

        Site(String owner, String name, MethodType type) {
            this.owner = owner;
            this.name = name;
            this.handles = new ClassValue<>() {
                @Override
                protected MethodHandle computeValue(Class<?> receiver) {
                    return resolve(receiver, name, type);
                }
            };
        }
    }
}
