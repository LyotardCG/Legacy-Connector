package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A translated mod's cast to one of its accessor-only mixin interfaces ({@code AccessorCasts1201} puts this before each). Mixin makes every object of
 * the target class one of them; an object of a layer class that stands in for a subclass of the target in the legacy API is not
 * ({@code ForgeModelBakery.instance()} was a {@code ModelBakery} in Forge 40, Botania casts it to its {@code ModelBakery} accessor): the cast failed,
 * and with it the rest of the handler (Botania's render layers, renderers and item properties). Such an object is answered by a proxy of the
 * interface that resolves each accessor on the object: its public method of that name and parameters, else its field named by the accessor
 * ({@code getFoo}/{@code isFoo}/{@code setFoo}, {@code callFoo}/{@code invokeFoo}), else the default value (logged once per method).
 */
public final class AccessorCasts {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Accessors");
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private AccessorCasts() {}

    /** Every interface name of a class, its superclasses' and their superinterfaces' included. */
    private static final ClassValue<Set<String>> INTERFACES = new ClassValue<>() {
        @Override
        protected Set<String> computeValue(Class<?> type) {
            Set<String> out = new java.util.HashSet<>();
            java.util.ArrayDeque<Class<?>> todo = new java.util.ArrayDeque<>();
            for (Class<?> c = type; c != null; c = c.getSuperclass()) todo.addAll(java.util.Arrays.asList(c.getInterfaces()));
            while (!todo.isEmpty()) {
                Class<?> i = todo.poll();
                if (out.add(i.getName())) todo.addAll(java.util.Arrays.asList(i.getInterfaces()));
            }
            return Set.copyOf(out);
        }
    };

    private static final StackWalker WALKER = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    /**
     * {@code accessor} is the interface's binary name: the mod's own cast resolves the class right after this, as before; this never loads it for an
     * object that is one (Mixin refuses a mixin class loaded other than through its target).
     */
    public static Object cast(Object o, String accessor) {
        if (o == null || INTERFACES.get(o.getClass()).contains(accessor)) return o;
        Class<?> itf;
        try {
            itf = Class.forName(accessor, false, WALKER.getCallerClass().getClassLoader());
        } catch (ClassNotFoundException | RuntimeException | Error e) {
            return o;   // the cast fails as it did (Mixin's IllegalClassLoadError is an Error of its own)
        }
        if (itf.isInstance(o) || !itf.isInterface()) return o;
        if (REPORTED.add(accessor + "<-" + o.getClass().getName())) {
            LOG.info("{} is not a {} (an accessor mixin of a class the layer's {} stands in for): its accessors are answered from the object",
                    o.getClass().getName(), accessor, o.getClass().getSimpleName());
        }
        return Proxy.newProxyInstance(itf.getClassLoader(), new Class<?>[] {itf}, new Handler(o));
    }

    private record Handler(Object target) implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> args[0] == proxy || target.equals(args[0]);
                    case "hashCode" -> target.hashCode();
                    default -> target.toString();
                };
            }
            Object[] a = args == null ? new Object[0] : args;
            // the object's own method first: an accessor the loader gave a body (a field Minecraft dropped) is written for the mixin's target,
            // which the proxy is not
            Method own = method(target.getClass(), method.getName(), method.getParameterTypes());
            if (own != null) return own.invoke(target, a);
            if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
            String name = method.getName();
            for (String prefix : new String[] {"get", "is", "set", "call", "invoke"}) {
                if (!name.startsWith(prefix) || name.length() == prefix.length()) continue;
                String base = name.substring(prefix.length());
                String member = Character.toLowerCase(base.charAt(0)) + base.substring(1);
                if (prefix.equals("call") || prefix.equals("invoke")) {
                    Method m = method(target.getClass(), member, method.getParameterTypes());
                    if (m != null) return m.invoke(target, a);
                    continue;
                }
                Field f = field(target.getClass(), member);
                if (f == null) f = field(target.getClass(), member.toUpperCase(Locale.ROOT));
                if (f == null) continue;
                if (prefix.equals("set") && a.length == 1) {
                    f.set(Modifier.isStatic(f.getModifiers()) ? null : target, a[0]);
                    return null;
                }
                if (a.length == 0) return f.get(Modifier.isStatic(f.getModifiers()) ? null : target);
            }
            if (REPORTED.add(method.getDeclaringClass().getName() + "." + name)) {
                LOG.warn("Accessor {}.{} has nothing to read on {}; it answers the default value", method.getDeclaringClass().getName(), name,
                        target.getClass().getName());
            }
            return zero(method.getReturnType());
        }
    }

    private static Method method(Class<?> c, String name, Class<?>[] params) {
        try {
            Method m = org.kylebeep.legacyconnector.util.Declared.publicMethod(c, name, params);
            return Modifier.isStatic(m.getModifiers()) ? null : m;
        } catch (NoSuchMethodException | LinkageError e) {
            return null;
        }
    }

    private static Field field(Class<?> c, String name) {
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            try {
                Field f = org.kylebeep.legacyconnector.util.Declared.field(k, name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException | RuntimeException | LinkageError e) {
                // next superclass
            }
        }
        return null;
    }

    private static Object zero(Class<?> t) {
        if (!t.isPrimitive() || t == void.class) return null;
        if (t == boolean.class) return false;
        if (t == char.class) return '\0';
        if (t == long.class) return 0L;
        if (t == float.class) return 0f;
        if (t == double.class) return 0d;
        if (t == byte.class) return (byte) 0;
        if (t == short.class) return (short) 0;
        return 0;
    }
}
