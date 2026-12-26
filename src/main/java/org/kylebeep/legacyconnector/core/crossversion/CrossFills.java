package org.kylebeep.legacyconnector.core.crossversion;

import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.kylebeep.legacyconnector.util.Declared;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Members a mod's newer version added to its API, for add-ons of that version running on the older one: static methods of a fill class stand for
 * them (an instance member's receiver comes first, a constructor is {@code create}, a field its getter's name). The table
 * {@code legacyconnector/cross-fills.tsv} names the fill class of each API class; the loader reads the same table ({@code CrossFillTable}), so
 * an add-on whose only missing members are filled counts as fitting. A fill also wins over a member the older version has.
 */
public final class CrossFills {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    static final String TABLE = "/legacyconnector/cross-fills.tsv";

    /** API class (internal name) to the fill class's name and the members it fills. */
    private static final Map<String, Map<String, String>> FILLS = read();

    private CrossFills() {}

    /** The table's lines, {@code include} rows replaced by the lines of the resources they name (as the loader reads it); none when it is absent. */
    static List<String> lines(String resource) throws java.io.IOException {
        List<String> out = new ArrayList<>();
        try (InputStream in = CrossFills.class.getResourceAsStream(resource)) {
            if (in == null) return out;
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList()) {
                if (l.startsWith("include\t")) out.addAll(lines("/" + l.substring("include\t".length()).strip()));
                else out.add(l);
            }
        }
        return out;
    }

    private static Map<String, Map<String, String>> read() {
        Map<String, Map<String, String>> out = new HashMap<>();
        try {
            for (String l : lines(TABLE)) {
                String[] c = l.split("\t");
                if (c.length < 4 || !c[0].equals("members")) continue;
                var members = out.computeIfAbsent(c[1], k -> new HashMap<>());
                for (String m : c[3].split(",")) members.put(m.strip(), c[2].replace('/', '.'));
            }
        } catch (java.io.IOException e) {
            LOG.warn("Legacy Connector: {} cannot be read: {}", TABLE, e.toString());
        }
        return out;
    }

    /**
     * Runs the {@code init} classes' {@code install()} of the APIs an older version's jar serves in this game (the anchor class is there, and the
     * loader counted the mod as fitting). Called once, before the newer family's mods are set up.
     */
    /**
     * Whether an {@code api} row ({@code api  version  anchor  holder-family:mod}) applies to {@code family}'s add-ons: the loader lists the mods of
     * another version that count as loaded as {@code family:mod} pairs of the family that calls them ({@code 1.12.2:botania} for 1.7.10 Botania
     * serving 1.12.2 add-ons), not of the family holding the mod.
     */
    static boolean apiActive(String[] row, String family, String crossVersionMods) {
        if (row.length <= 3 || !row[1].equals(family)) return false;
        String wanted = family + ":" + row[3].substring(row[3].indexOf(':') + 1);
        for (String pair : crossVersionMods.split(",")) if (pair.strip().equals(wanted)) return true;
        return false;
    }

    public static void install(String family) {
        try {
            boolean active = false;
            for (String l : lines(TABLE)) {
                String[] c = l.split("\t");
                if (c[0].equals("api")) {
                    active = apiActive(c, family, org.kylebeep.legacyconnector.core.flags.Flags.CROSS_VERSION_MODS.get(""));
                } else if (active && c[0].equals("init")) {
                    try {
                        Declared.publicMethod(Class.forName(c[1].replace('/', '.'), true, CrossFills.class.getClassLoader()), "install").invoke(null);
                    } catch (ReflectiveOperationException | LinkageError e) {
                        LOG.error("Legacy Connector: {} could not be set up", c[1], e);
                    }
                }
            }
        } catch (java.io.IOException e) {
            LOG.warn("Legacy Connector: {} cannot be read: {}", TABLE, e.toString());
        }
    }

    /** The fill of a member as a handle of exactly {@code type}'s shape, or null when the member is not filled (or not with these parameters). */
    static MethodHandle find(MethodHandles.Lookup caller, String owner, String member, MethodType type, int kind) throws ReflectiveOperationException {
        var members = FILLS.get(owner);
        String fill = members == null ? null : members.get(member);
        if (fill == null) return null;
        // a constructor: create(args) for new, superInit(self, args) for a subclass's super(...) whose shape the class lacks (the loader runs the
        // class's no-argument constructor first)
        String name = member.equals("<init>") ? (kind == CrossCalls.SPECIAL ? "superInit" : "create") : member;
        if (kind == CrossCalls.PUT_FIELD || kind == CrossCalls.PUT_STATIC) return null;
        Class<?> c = Class.forName(fill, true, CrossFills.class.getClassLoader());
        List<Method> fits = new ArrayList<>();
        for (Method m : Declared.methods(c)) {
            if (!m.getName().equals(name) || !Modifier.isStatic(m.getModifiers()) || !Modifier.isPublic(m.getModifiers()) || m.getParameterCount() != type.parameterCount()) continue;
            boolean ok = true;
            for (int i = 0; ok && i < type.parameterCount(); i++) {
                Class<?> a = type.parameterType(i), b = m.getParameterTypes()[i];
                ok = a == b || !a.isPrimitive() && !b.isPrimitive() && b.isAssignableFrom(a);
            }
            if (ok) fits.add(m);
        }
        if (fits.size() != 1) return null;
        MethodHandle h = MethodHandles.publicLookup().unreflect(fits.get(0)).asFixedArity(); // the caller passes a varargs array itself
        // the fill class knows the older mod's classes only as Object
        return h.asType(type);
    }
}
