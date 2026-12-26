package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.kylebeep.legacyconnector.loader.mapping.NotchNames;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

/**
 * 1.4.7's game classes under the obfuscated names of 1.3.2, for the coremods of 1.3.2 jars (hosted as 1.4.7, {@link Notch125To147}). Such a transformer runs from
 * the jar as shipped and names its targets as 1.3.2 did: shown 1.4.7's class {@code agu} it patches whatever class has that name now. It is shown the class 1.4.7
 * has for 1.3.2's {@code agu} instead, and what it returns is renamed back. A class or member the join table does not have gets a name no transformer asks for.
 *
 * <p>The same between the mods of a set with jars of both versions: a 1.4.7 mod's class is shown to a 1.3.2 coremod like a game class, and a 1.3.2 mod's class to a
 * 1.4.7 coremod the other way round ({@link #throughHostNames}).
 */
final class Notch132View {
    /** Prefix of a 1.4.7 class or member without a 1.3.2 counterpart, taken off again on the way back. */
    static final String UNJOINED = "mcc147$";
    /** The same for 1.3.2 names without a 1.4.7 counterpart, in a 1.3.2 mod's class shown to a 1.4.7 coremod. */
    static final String UNJOINED_132 = "mcc132$";

    /** A mod class of the set: its supertypes as the jar names them, and whether that jar is of 1.3.2. */
    record ModClass(String[] supers, boolean from132) {}

    private final Notch125To147.Table table;
    private final NotchNames n147;
    private final java.util.function.Function<String, ModClass> mods;
    /** {@code M|F owner.name desc} of 1.4.7 to the 1.3.2 name. */
    private final Map<String, String> back = new HashMap<>();
    /** {@code M|F owner.name desc} as shown (1.3.2 owner and name, the 1.4.7 descriptor in 1.3.2's class names) to the 1.4.7 name: members 1.4 retyped too. */
    private final Map<String, String> forth = new HashMap<>();

    final Remapper toSource = new Remapper() {
        @Override
        public String map(String c) {
            String s = table.classesBack.get(c);
            return s != null ? s : isGame(c) && c.indexOf('/') < 0 ? UNJOINED + c : c;
        }

        @Override
        public String mapMethodName(String owner, String name, String desc) {
            return source("M", owner, name, desc);
        }

        @Override
        public String mapFieldName(String owner, String name, String desc) {
            return source("F", owner, name, desc);
        }
    };

    final Remapper toHost = new Remapper() {
        @Override
        public String map(String c) {
            return c.startsWith(UNJOINED) ? c.substring(UNJOINED.length()) : table.classes.getOrDefault(c, c);
        }

        @Override
        public String mapMethodName(String owner, String name, String desc) {
            return host("M", owner, name, desc);
        }

        @Override
        public String mapFieldName(String owner, String name, String desc) {
            return host("F", owner, name, desc);
        }
    };

    Notch132View(Notch125To147.Table table, NotchNames n147) {
        this(table, n147, c -> null);
    }

    /** @param mods the mod classes of the set, by name; null for a class no jar has */
    Notch132View(Notch125To147.Table table, NotchNames n147, java.util.function.Function<String, ModClass> mods) {
        this.mods = mods;
        this.table = table;
        this.n147 = n147;
        // sorted: two 1.3.2 members joined to one of 1.4.7 give the same answer in every launch; members with the same descriptor before retyped ones
        for (boolean retyped : new boolean[] {false, true}) {
            for (var e : new java.util.TreeMap<>(table.members).entrySet()) {
                char kind = e.getKey().charAt(0);
                if (kind != 'M' && kind != 'F') continue; // unjoined and bridged rows name no member of 1.4.7's class
                String member = e.getKey().substring(2);
                int dot = member.indexOf('.');
                String owner = member.substring(0, dot), name = member.substring(dot + 1, member.lastIndexOf(' '));
                String[] to = e.getValue();
                if (!to[0].equals(table.classes.get(owner))) continue; // moved to another class: not a member of the class shown
                String shown = kind + " " + owner + "." + name + " " + toSource.mapDesc(to[2]);
                if (retyped == shown.equals(e.getKey())) continue;
                String key = kind + " " + to[0] + "." + to[1] + " " + to[2];
                // a name another member of the class is shown under already: this one stays without
                if (!back.containsKey(key) && forth.putIfAbsent(shown, to[1]) == null) back.put(key, name);
            }
        }
    }

    private boolean isGame(String c) {
        return n147.supertypes(c) != null;
    }

    /** A game class or a mod's, which can inherit game members. */
    private boolean isKnown(String c) {
        return isGame(c) || mods.apply(c) != null;
    }

    /** Supertypes in 1.4.7's names. */
    private String[] supers(String c147) {
        String[] game = n147.supertypes(c147);
        if (game != null) return game;
        ModClass mod = mods.apply(c147);
        if (mod == null || !mod.from132) return mod == null ? null : mod.supers;
        String[] out = mod.supers.clone();
        for (int i = 0; i < out.length; i++) if (out[i] != null) out[i] = table.classes.getOrDefault(out[i], out[i]);
        return out;
    }

    private boolean belowGame(String c147) {
        return up(c147, c -> isGame(c) && !c.startsWith("java/") ? c : null) != null;
    }

    private interface Lookup {
        String at(String owner147);
    }

    /** The first answer up the 1.4.7 hierarchy from {@code owner147}. */
    private String up(String owner147, Lookup lookup) {
        Set<String> seen = new HashSet<>();
        ArrayDeque<String> todo = new ArrayDeque<>();
        todo.add(owner147);
        while (!todo.isEmpty()) {
            String c = todo.poll();
            if (!seen.add(c)) continue;
            String found = lookup.at(c);
            if (found != null) return found;
            String[] supers = supers(c);
            if (supers != null) for (String s : supers) if (s != null) todo.add(s);
        }
        return null;
    }

    private String source(String kind, String owner, String name, String desc) {
        if (name.startsWith("<") || !isKnown(owner)) return name;
        String s = up(owner, c -> back.get(kind + " " + c + "." + name + " " + desc));
        // a member of a superclass whose name another member of this class is shown under would come back as that one
        if (s != null && host(kind, toSource.map(owner), s, toSource.mapDesc(desc)).equals(name)) return s;
        // an obfuscated member the table does not have; toString, run and the like keep their names
        String srg = kind.equals("M") ? n147.method(owner, name, desc, null) : n147.field(owner, name, null);
        return srg == null || srg.equals(name) ? name : UNJOINED + name;
    }

    private String host(String kind, String owner, String name, String desc) {
        if (name.startsWith(UNJOINED)) return name.substring(UNJOINED.length());
        String owner147 = toHost.map(owner);
        String h = name.startsWith("<") || !isKnown(owner147) ? null : hostOrNull(kind, owner147, name, desc);
        return h != null ? h : name;
    }

    private String hostOrNull(String kind, String owner147, String name, String desc) {
        return up(owner147, c -> {
            String shown = toSource.map(c);
            String key = kind + " " + shown + "." + name + " " + desc;
            String as = forth.get(key);
            if (as != null) return as;
            // the transformer's own references carry 1.3.2's descriptor
            String[] to = table.members.get(key);
            return to != null && to[0].equals(c) ? to[1] : null;
        });
    }

    private static byte[] remap(byte[] bytes, Remapper remapper) {
        ClassWriter w = new ClassWriter(0);
        new ClassReader(bytes).accept(new ClassRemapper(w, remapper), 0);
        return w.toByteArray();
    }

    /**
     * A 1.3.2 mod's class as a 1.4.7 coremod knows such code: renamed, given to {@code transformer}, and back. Which name stood for which is remembered on the way
     * there, so everything the coremod leaves alone comes back exactly; what it adds is renamed by the table. Null when it changed nothing.
     */
    byte[] throughHostNames(byte[] bytes132, java.util.function.UnaryOperator<byte[]> transformer) {
        Map<String, String> classes = new HashMap<>(), members = new HashMap<>();
        Remapper there = new Remapper() {
            @Override
            public String map(String c) {
                String to = table.classes.get(c);
                if (to == null) to = c.indexOf('/') < 0 && isGame(c) && mods.apply(c) == null ? UNJOINED_132 + c : c;
                if (!to.equals(c)) classes.putIfAbsent(to, c);
                return to;
            }

            private String member(String kind, String owner, String name, String desc) {
                String owner147 = table.classes.getOrDefault(owner, owner);
                if (name.startsWith("<") || !isKnown(owner147)) return name;
                String to = hostOrNull(kind, owner147, name, desc);
                // an obfuscated name the table does not have would be another member of 1.4.7's class
                if (to == null) to = name.length() <= 2 && belowGame(owner147) ? UNJOINED_132 + name : name;
                if (!to.equals(name)) members.putIfAbsent(kind + " " + map(owner) + "." + to + " " + mapDesc(desc), name);
                return to;
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                return member("M", owner, name, desc);
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                return member("F", owner, name, desc);
            }
        };
        Remapper home = new Remapper() {
            @Override
            public String map(String c) {
                String was = classes.get(c);
                return was != null ? was : toSource.map(c);
            }

            private String member(String kind, String owner, String name, String desc) {
                if (name.startsWith(UNJOINED_132)) return name.substring(UNJOINED_132.length());
                String was = members.get(kind + " " + owner + "." + name + " " + desc);
                return was != null ? was : source(kind, owner, name, desc);
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                return member("M", owner, name, desc);
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                return member("F", owner, name, desc);
            }
        };
        byte[] shown = remap(bytes132, there);
        byte[] next = transformer.apply(shown.clone());
        if (next == null || java.util.Arrays.equals(next, shown) || !LegacyCoreModTransformers.changedStructure(shown, next)) return null;
        return remap(next, home);
    }

    byte[] shown(byte[] bytes147) {
        return remap(bytes147, toSource);
    }

    byte[] back(byte[] bytes132) {
        return remap(bytes132, toHost);
    }
}
