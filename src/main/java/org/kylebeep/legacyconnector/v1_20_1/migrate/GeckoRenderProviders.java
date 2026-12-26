package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Supplier;

/**
 * The part of GeckoLib's old render provider that items use on a dedicated server too: a mod's item makes the supplier when it is constructed. The calls
 * only the client makes are in {@link GeckoClientRenderProviders}; a client type here would keep a server from loading such an item.
 */
public final class GeckoRenderProviders {
    private GeckoRenderProviders() {}

    /** {@code GeoItem.makeRenderer(item)}, which a mod's item keeps in a field of its own; GeckoLib 4.9 keeps the provider in the item's animation cache. */
    public static Supplier<Object> makeRenderer(Object item) {
        return () -> call(method(item, "getRenderProvider"), item);
    }

    /** The method as a public GeckoLib interface declares it: the mod's own class need not be public, and may have one of that name with another result. */
    static Method method(Object target, String name, Class<?>... parameters) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            for (Class<?> i : c.getInterfaces()) {
                Method m = declared(i, name, parameters);
                if (m != null) return m;
            }
        }
        throw new IllegalStateException(target.getClass().getName() + " has no " + name + " of GeckoLib's");
    }

    private static Method declared(Class<?> type, String name, Class<?>... parameters) {
        if (type.getName().startsWith("software.bernie.geckolib.")) {
            try {
                return type.getDeclaredMethod(name, parameters);
            } catch (NoSuchMethodException e) {
                // one of the interfaces it extends
            }
        }
        for (Class<?> i : type.getInterfaces()) {
            Method m = declared(i, name, parameters);
            if (m != null) return m;
        }
        return null;
    }

    static Object call(Method method, Object target, Object... arguments) {
        try {
            return method.invoke(target, arguments);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error r) throw r;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
