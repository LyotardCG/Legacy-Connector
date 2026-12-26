package org.kylebeep.legacyconnector.forge;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Reflection by Mojang member names in a released game, where Minecraft's members carry SRG names (f_12345_, m_12345_).
 * The release build redirects the runtime's Class/Lookup member lookups here ({@code SrgReflectRewriter}): the plain name is
 * tried first (development, the runtime's own classes, JDK), then the SRG name from {@link #TABLE}, which the build writes.
 */
public final class SrgReflect {
    public static final String TABLE = "legacyconnector/srg-members.txt";
    private static volatile Map<String, String> table;

    private SrgReflect() {}

    private static Map<String, String> table() {
        Map<String, String> t = table;
        if (t != null) return t;
        t = new HashMap<>();
        try (InputStream in = SrgReflect.class.getClassLoader().getResourceAsStream(TABLE)) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line; (line = r.readLine()) != null; ) {
                    int sp = line.lastIndexOf(' ');
                    if (sp > 0) t.put(line.substring(0, sp), line.substring(sp + 1));
                }
            }
        } catch (Exception ignored) {
            // no table (development): plain names only
        }
        return table = t;
    }

    /** Key "owner name" for fields, "owner name(params)" for methods; owner in internal form. */
    private static String srg(Class<?> owner, String name, String params) {
        String key = owner.getName().replace('.', '/') + ' ' + name + (params == null ? "" : params);
        return table().get(key);
    }

    private static String params(Class<?>... types) {
        StringBuilder sb = new StringBuilder("(");
        if (types != null) for (Class<?> c : types) sb.append(c.descriptorString());
        return sb.append(')').toString();
    }

    private static String params(MethodType t) {
        String d = t.toMethodDescriptorString();
        return d.substring(0, d.indexOf(')') + 1);
    }

    /** The SRG name of the first class in c's hierarchy that maps this member, or null. */
    private static String srgInHierarchy(Class<?> c, String name, String params) {
        ArrayDeque<Class<?>> todo = new ArrayDeque<>();
        Set<Class<?>> seen = new HashSet<>();
        todo.add(c);
        while (!todo.isEmpty()) {
            Class<?> k = todo.poll();
            if (k == null || !seen.add(k)) continue;
            String s = srg(k, name, params);
            if (s != null) return s;
            todo.add(k.getSuperclass());
            for (Class<?> i : k.getInterfaces()) todo.add(i);
        }
        return null;
    }

    public static Field getDeclaredField(Class<?> c, String name) throws NoSuchFieldException {
        try {
            return c.getDeclaredField(name);
        } catch (NoSuchFieldException e) {
            String s = srg(c, name, null);
            if (s == null) throw e;
            return c.getDeclaredField(s);
        }
    }

    public static Field getField(Class<?> c, String name) throws NoSuchFieldException {
        try {
            return c.getField(name);
        } catch (NoSuchFieldException e) {
            String s = srgInHierarchy(c, name, null);
            if (s == null) throw e;
            return c.getField(s);
        }
    }

    public static Method getDeclaredMethod(Class<?> c, String name, Class<?>... types) throws NoSuchMethodException {
        try {
            return c.getDeclaredMethod(name, types);
        } catch (NoSuchMethodException e) {
            String s = srg(c, name, params(types));
            if (s == null) throw e;
            return c.getDeclaredMethod(s, types);
        }
    }

    public static Method getMethod(Class<?> c, String name, Class<?>... types) throws NoSuchMethodException {
        try {
            return c.getMethod(name, types);
        } catch (NoSuchMethodException e) {
            String s = srgInHierarchy(c, name, params(types));
            if (s == null) throw e;
            return c.getMethod(s, types);
        }
    }

    public static MethodHandle findVirtual(MethodHandles.Lookup l, Class<?> c, String name, MethodType t) throws NoSuchMethodException, IllegalAccessException {
        try {
            return l.findVirtual(c, name, t);
        } catch (NoSuchMethodException e) {
            String s = srgInHierarchy(c, name, params(t));
            if (s == null) throw e;
            return l.findVirtual(c, s, t);
        }
    }

    public static MethodHandle findStatic(MethodHandles.Lookup l, Class<?> c, String name, MethodType t) throws NoSuchMethodException, IllegalAccessException {
        try {
            return l.findStatic(c, name, t);
        } catch (NoSuchMethodException e) {
            String s = srgInHierarchy(c, name, params(t));
            if (s == null) throw e;
            return l.findStatic(c, s, t);
        }
    }

    public static MethodHandle findSpecial(MethodHandles.Lookup l, Class<?> c, String name, MethodType t, Class<?> caller) throws NoSuchMethodException, IllegalAccessException {
        try {
            return l.findSpecial(c, name, t, caller);
        } catch (NoSuchMethodException e) {
            String s = srgInHierarchy(c, name, params(t));
            if (s == null) throw e;
            return l.findSpecial(c, s, t, caller);
        }
    }

    private static String fieldName(Class<?> c, String name, NoSuchFieldException e) throws NoSuchFieldException {
        String s = srgInHierarchy(c, name, null);
        if (s == null) throw e;
        return s;
    }

    public static MethodHandle findGetter(MethodHandles.Lookup l, Class<?> c, String name, Class<?> type) throws NoSuchFieldException, IllegalAccessException {
        try { return l.findGetter(c, name, type); } catch (NoSuchFieldException e) { return l.findGetter(c, fieldName(c, name, e), type); }
    }

    public static MethodHandle findSetter(MethodHandles.Lookup l, Class<?> c, String name, Class<?> type) throws NoSuchFieldException, IllegalAccessException {
        try { return l.findSetter(c, name, type); } catch (NoSuchFieldException e) { return l.findSetter(c, fieldName(c, name, e), type); }
    }

    public static MethodHandle findStaticGetter(MethodHandles.Lookup l, Class<?> c, String name, Class<?> type) throws NoSuchFieldException, IllegalAccessException {
        try { return l.findStaticGetter(c, name, type); } catch (NoSuchFieldException e) { return l.findStaticGetter(c, fieldName(c, name, e), type); }
    }

    public static MethodHandle findStaticSetter(MethodHandles.Lookup l, Class<?> c, String name, Class<?> type) throws NoSuchFieldException, IllegalAccessException {
        try { return l.findStaticSetter(c, name, type); } catch (NoSuchFieldException e) { return l.findStaticSetter(c, fieldName(c, name, e), type); }
    }

    public static VarHandle findVarHandle(MethodHandles.Lookup l, Class<?> c, String name, Class<?> type) throws NoSuchFieldException, IllegalAccessException {
        try { return l.findVarHandle(c, name, type); } catch (NoSuchFieldException e) { return l.findVarHandle(c, fieldName(c, name, e), type); }
    }

    public static VarHandle findStaticVarHandle(MethodHandles.Lookup l, Class<?> c, String name, Class<?> type) throws NoSuchFieldException, IllegalAccessException {
        try { return l.findStaticVarHandle(c, name, type); } catch (NoSuchFieldException e) { return l.findStaticVarHandle(c, fieldName(c, name, e), type); }
    }
}
