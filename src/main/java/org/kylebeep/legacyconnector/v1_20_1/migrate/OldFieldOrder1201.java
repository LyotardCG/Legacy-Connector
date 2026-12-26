package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code Class.getDeclaredFields()} of a game class, in the order the calling mod's version declared them: a mod that takes a private field by its position
 * ({@code RecipeManager.class.getDeclaredFields()[2]}, the recipes until 1.20.1) gets the field it meant. Each old field is what a lookup by its name
 * finds: the game's own, or the stand-in of its access row ({@link FieldAccessRows1201}); one nothing answers keeps its place as a stand-in that reads as
 * null. The fields only 1.21.1 has come after them. The order comes from {@code legacyconnector/field-order/in-place.tsv} (the loader's
 * {@code FieldOrderTable}, made at build time); 1.13.2 has no such table, and fields Forge itself added are not in it.
 *
 * <p>A class with static fields only ({@code Blocks}, {@code Items}) is a list of constants that mods walk by name and type: it stays as it is.</p>
 */
public final class OldFieldOrder1201 {
    private OldFieldOrder1201() {}

    private static volatile Map<String, Map<String, String[]>> orders;   // class -> version -> field names

    /** What {@code owner.getDeclaredFields()} answers the mod on the stack; {@code own}: what it answers today. */
    public static Field[] view(Class<?> owner, Field[] own) {
        boolean constants = true;
        for (Field f : own) constants &= Modifier.isStatic(f.getModifiers());
        return constants ? own : ordered(owner, own);
    }

    /** The field the calling mod's version declared at {@code index}. */
    public static Field at(Class<?> owner, int index) {
        Field[] fields = ordered(owner, owner.getDeclaredFields());
        if (index < 0 || index >= fields.length) throw new IllegalArgumentException(owner.getName() + " has no field #" + index);
        return fields[index];
    }

    private static Field[] ordered(Class<?> owner, Field[] own) {
        Map<String, String[]> byVersion = orders().get(owner.getName().replace('.', '/'));
        if (byVersion == null) return own;
        String[] names = byVersion.get(FieldAccessRows1201.callerSource());
        return names == null ? own : arrange(own, names, name -> find(owner, name));
    }

    /** {@code names} in their order, each the field of {@code own} or what {@code missing} answers, then the rest of {@code own}. */
    static Field[] arrange(Field[] own, String[] names, java.util.function.Function<String, Field> missing) {
        Map<String, Field> left = new LinkedHashMap<>();
        for (Field f : own) left.put(f.getName(), f);
        List<Field> out = new ArrayList<>(own.length + names.length);
        for (String name : names) {
            Field real = left.remove(name);
            out.add(real != null ? org.kylebeep.legacyconnector.v1_16_5.migrate.ReflectedFields1165.retyped(real) : missing.apply(name));
        }
        out.addAll(left.values());
        return out.toArray(new Field[0]);
    }

    private static Field find(Class<?> owner, String name) {
        try {
            return legacyconnector.v1_20_1.Early1201.classGetDeclaredField(owner, name);
        } catch (NoSuchFieldException e) {
            return org.kylebeep.legacyconnector.v1_16_5.migrate.ReflectedFields1165.absent();
        }
    }

    private static Map<String, Map<String, String[]>> orders() {
        Map<String, Map<String, String[]>> o = orders;
        if (o != null) return o;
        String text = "";
        try (InputStream in = OldFieldOrder1201.class.getClassLoader().getResourceAsStream("legacyconnector/field-order/in-place.tsv")) {
            if (in != null) text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            // no table: today's order
        }
        return orders = parse(text);
    }

    static Map<String, Map<String, String[]>> parse(String text) {
        Map<String, Map<String, String[]>> out = new HashMap<>();
        for (String l : text.split("\\R")) {
            String[] c = l.split("\t");
            if (c.length != 3) continue;
            String[] names = c[2].split(" ");
            for (String version : c[0].split(",")) out.computeIfAbsent(c[1], k -> new HashMap<>()).put(version, names);
        }
        return out;
    }
}
