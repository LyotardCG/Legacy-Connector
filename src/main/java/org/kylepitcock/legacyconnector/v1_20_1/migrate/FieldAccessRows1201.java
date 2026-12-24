package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The forward stages' access rows of game fields that 1.21.1 no longer has, read so that a REFLECTIVE access by name answers as a direct one does.
 * A mod that reads {@code SpawnEggItem.color1} directly is sent to a helper by the row {@code $get$color1} of {@code mc-calls.tsv}; the same mod
 * looking the field up by name ({@code ObfuscationReflectionHelper.findField}, {@code getPrivateValue}) found nothing, and the lookup failed, often in a
 * class initializer. Rows taken:
 * <ul>
 *   <li>{@code mc-calls.tsv} {@code owner $get$name ()T helper method [desc]} and {@code $set$name (T)V}: a static helper that takes the object the
 *   field was read of first (an instance field) or nothing (a static field);</li>
 *   <li>{@code mc-fields.tsv} {@code owner name desc - none Helper.method}: a static field whose value a helper without arguments produces.</li>
 * </ul>
 * A row names its owner as its stage's source version named the class (1.21.1 keeps most of these names); a lookup matches the class asked for or one
 * of its super classes. Only fields the game class does not have come here: a lookup that finds a real field never asks.
 */
public final class FieldAccessRows1201 {
    /** Each forward stage's table directory and helper package (the loader's {@code ForwardStage.ALL}; {@code FieldAccessRows1201Test} compares). */
    static final List<String[]> STAGES = List.of(
            new String[] {"1.15.2", "org.kylepitcock.legacyconnector.v1_15_2.migrate."},
            new String[] {"1.16.5", "org.kylepitcock.legacyconnector.v1_16_5.migrate."},
            new String[] {"1.17.1", "org.kylepitcock.legacyconnector.v1_17_1.migrate."},
            new String[] {"1.18.2", "org.kylepitcock.legacyconnector.v1_18_2.migrate."},
            new String[] {"1.19.2", "org.kylepitcock.legacyconnector.v1_19_2.migrate."},
            new String[] {"1.20.1", "org.kylepitcock.legacyconnector.v1_20_1.migrate."});

    /** A field's helpers: class and method names, and the method descriptor when the row gives one (null: by name and argument count). */
    record Row(String owner, String getterClass, String getter, String getterDesc, String setterClass, String setter, String setterDesc) {
        Row withGetter(String c, String m, String d) {
            return getter != null ? this : new Row(owner, c, m, d, setterClass, setter, setterDesc);
        }

        Row withSetter(String c, String m, String d) {
            return setter != null ? this : new Row(owner, getterClass, getter, getterDesc, c, m, d);
        }
    }

    /** How a reflective access reaches the field's helpers; {@code instance}: the helpers take the object the field belongs to first. */
    public record Accessor(String field, Method getter, Method setter, boolean instance) {
        public Object get(Object target) {
            if (getter == null) throw new IllegalStateException("Legacy Connector: " + field + " cannot be read (no helper)");
            try {
                return instance ? getter.invoke(null, target) : getter.invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Legacy Connector: reading " + field, e.getCause() != null ? e.getCause() : e);
            }
        }

        public void set(Object target, Object value) {
            // a field the layer only answers reads of: a 1.21.1 game has nothing a write could change (as for the stand-ins of ReflectedFields1165)
            if (setter == null) return;
            try {
                if (instance) setter.invoke(null, target, value);
                else setter.invoke(null, value);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Legacy Connector: writing " + field, e.getCause() != null ? e.getCause() : e);
            }
        }
    }

    /** The helper package of {@code mc-fields.tsv} rows of every stage: the last stage's ({@code Mc1201Tables.HELPER_PACKAGE}). */
    static final String FIELD_HELPERS = "org.kylepitcock.legacyconnector.v1_20_1.migrate.";

    private static volatile Map<String, Row[]> rows;
    private static final Map<String, java.util.Optional<Accessor>> ACCESSORS = new java.util.concurrent.ConcurrentHashMap<>();

    private FieldAccessRows1201() {}

    /**
     * The accessor of {@code owner.name} (or a super class's field of that name) from the access rows, or null when no row names it. A field whose
     * old type differs between versions (1.16's {@code ItemPredicate.tag}, an {@code ITag}; 1.20.1's, a {@code TagKey}) has a row per stage: the
     * caller gets the row of the first stage from its own version on, the one its direct access of the field goes through.
     */
    public static Accessor find(Class<?> owner, String name) {
        return find(owner, name, callerStage());
    }

    static Accessor find(Class<?> owner, String name, int fromStage) {
        if (owner == null || name == null) return null;
        for (Class<?> c : withSupers(owner)) {
            String key = c.getName().replace('.', '/') + "." + name;
            Row[] staged = rows().get(key);
            if (staged == null) continue;
            int stage = Math.max(0, Math.min(fromStage, staged.length - 1));
            while (stage < staged.length && staged[stage] == null) stage++;
            // no row from the caller's stage on: an earlier stage's is the nearest the layer has
            if (stage == staged.length) for (stage = staged.length - 1; stage > 0 && staged[stage] == null; stage--) { }
            Row row = staged[stage];
            if (row == null) continue;
            return ACCESSORS.computeIfAbsent(key + "#" + stage, k -> java.util.Optional.ofNullable(accessor(key, row))).orElse(null);
        }
        return null;
    }

    /** The class, its super classes, then the interfaces of all of them (a 1.16 class that became an interface plus an implementation keeps its row on the interface). */
    private static List<Class<?>> withSupers(Class<?> owner) {
        List<Class<?>> out = new java.util.ArrayList<>();
        for (Class<?> c = owner; c != null && c != Object.class; c = c.getSuperclass()) out.add(c);
        for (int i = 0; i < out.size(); i++) {
            for (Class<?> itf : out.get(i).getInterfaces()) if (!out.contains(itf)) out.add(itf);
        }
        return out;
    }

    /** The stage index of the nearest translated mod on the stack (its source version's stage), or 0 (the first) when there is none. */
    static int callerStage() {
        String version = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).walk(frames -> frames
                .map(StackWalker.StackFrame::getDeclaringClass)
                .filter(org.kylepitcock.legacyconnector.util.LegacyCallers::fromTranslatedJar)
                .map(org.kylepitcock.legacyconnector.util.LegacyCallers::writtenFor)
                .findFirst().orElse(""));
        return stageOf(version);
    }

    /** The stage whose source version {@code version} is (by minor version: 1.16.x is the first stage); 0 when it is none of them. */
    static int stageOf(String version) {
        for (int i = 0; i < STAGES.size(); i++) {
            String dir = STAGES.get(i)[0];
            String minor = dir.substring(0, dir.lastIndexOf('.'));
            if (version.equals(minor) || version.startsWith(minor + ".")) return i;
        }
        return 0;
    }

    private static Accessor accessor(String field, Row row) {
        Method getter = row.getter == null ? null : helper(row.owner, row.getterClass, row.getter, row.getterDesc, 0);
        Method setter = row.setter == null ? null : helper(row.owner, row.setterClass, row.setter, row.setterDesc, 1);
        if (getter == null && setter == null) return null;
        // the getter of an instance field takes the object; a static one nothing (the setter: one more, the value)
        boolean instance = getter != null ? getter.getParameterCount() == 1 : setter.getParameterCount() == 2;
        return new Accessor(field, getter, setter, instance);
    }

    /**
     * The static helper {@code cls.name}: by its descriptor when known, else the one taking {@code values} values, with or without the object first;
     * of overloads, the one taking the field's {@code owner} first (a helper's typed overload beside its {@code Object} one).
     */
    static Method helper(String owner, String cls, String name, String desc, int values) {
        Class<?> type;
        try {
            type = Class.forName(cls, false, FieldAccessRows1201.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
        Method found = null;
        boolean ambiguous = false;
        String ownerName = owner == null ? null : owner.replace('/', '.');
        for (Method m : type.getMethods()) {
            if (!m.getName().equals(name) || !Modifier.isStatic(m.getModifiers())) continue;
            if (desc != null) {
                if (descriptor(m).equals(desc)) return m;
                continue;
            }
            int n = m.getParameterCount();
            if (n != values && n != values + 1) continue;
            if (n == values + 1 && m.getParameterTypes()[0].getName().equals(ownerName)) return m;
            if (found != null) ambiguous = true;
            found = m;
        }
        // ambiguous without a descriptor or the owner's own overload: answer nothing rather than a wrong helper
        return ambiguous ? null : found;
    }

    static String descriptor(Method m) {
        return java.lang.invoke.MethodType.methodType(m.getReturnType(), m.getParameterTypes()).toMethodDescriptorString();
    }

    /** The access rows by {@code owner.field}: one per stage (null where that stage's tables have none). */
    static Map<String, Row[]> rows() {
        Map<String, Row[]> r = rows;
        if (r != null) return r;
        Map<String, Row[]> map = new HashMap<>();
        for (int i = 0; i < STAGES.size(); i++) {
            String[] stage = STAGES.get(i);
            for (String[] p : table(stage[0], "mc-calls.tsv")) {
                if (p.length < 5) continue;
                boolean get = p[1].startsWith("$get$"), set = p[1].startsWith("$set$");
                if (!get && !set) continue;
                String key = p[0] + "." + p[1].substring(5);
                String cls = helperClass(p[3], stage[1]);
                String desc = p.length > 5 && !p[5].equals("-") && p[5].startsWith("(") ? p[5] : null;
                Row[] staged = map.computeIfAbsent(key, k -> new Row[STAGES.size()]);
                Row row = staged[i] != null ? staged[i] : new Row(p[0], null, null, null, null, null, null);
                staged[i] = get ? row.withGetter(cls, p[4], desc) : row.withSetter(cls, p[4], desc);
            }
            for (String[] p : table(stage[0], "mc-fields.tsv")) {
                if (p.length < 6 || !p[4].equals("none") || p[5].indexOf('.') < 0) continue;
                int dot = p[5].lastIndexOf('.');
                String key = p[0] + "." + p[1];
                Row[] staged = map.computeIfAbsent(key, k -> new Row[STAGES.size()]);
                Row row = staged[i] != null ? staged[i] : new Row(p[0], null, null, null, null, null, null);
                // the loader calls these as {@code ()old type} in the last stage's helper package, whichever stage's table has the row (Mc1201ApiMappings)
                staged[i] = row.withGetter(helperClass(p[5].substring(0, dot), FIELD_HELPERS), p[5].substring(dot + 1), "()" + p[2]);
            }
        }
        rows = map;
        return map;
    }

    /** A row's helper class: an internal name with a package as given, a bare class name in the stage's helper package. */
    static String helperClass(String name, String stagePackage) {
        return name.contains("/") ? name.replace('/', '.') : stagePackage + name;
    }

    private static List<String[]> table(String dir, String file) {
        List<String[]> out = new java.util.ArrayList<>();
        // the runtime's own copy first (the shipped runtime cannot see the loader's tables), the loader's tables on a development classpath
        InputStream own = FieldAccessRows1201.class.getClassLoader().getResourceAsStream("legacyconnector/access-rows/" + dir + "/" + file);
        try (InputStream in = own != null ? own : FieldAccessRows1201.class.getClassLoader().getResourceAsStream("legacyconnector/forward/" + dir + "/" + file)) {
            if (in == null) return out;
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (l.isBlank() || l.startsWith("#")) continue;
                out.add(l.split("\t"));
            }
        } catch (IOException e) {
            // no table: no rows from it
        }
        return out;
    }
}
