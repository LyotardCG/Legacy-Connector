package org.kylebeep.legacyconnector.loader.transform;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.NeighbourMappings;
import org.kylebeep.legacyconnector.loader.mapping.NotchNames;
import org.kylebeep.legacyconnector.loader.synth.LegacyFields;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Jars built for the Minecraft release next to a supported one (1.4.5 is read as 1.4.7, 1.5.1 as 1.5.2): the API is the same, the obfuscation is not, so a part of the
 * letters means other members. Such a jar is renamed from its own obfuscation to the supported release's ({@link NeighbourMappings}) and is an ordinary jar of that release
 * from there on. {@link #pick} takes a neighbour only when it explains the jar strictly better: it resolves references the supported release's names do not and loses none
 * that those resolve.
 * <p>Limits: the hierarchy is the jar's own (a class that extends a game class through a class of another jar keeps its own letters), and coremods see the jar's bytes unrenamed.
 */
public final class NeighbourNames {
    /** Supported release to the neighbours with a table. */
    private static final Map<String, List<String>> NEIGHBOURS = Map.of("1.4.7", List.of("1.4.5"), "1.5.2", List.of("1.5.1"));
    private static final Map<String, NeighbourNames> TABLES = new HashMap<>();

    private final String id;
    private final NotchNames base;
    private final LegacyVersion version;
    private final Map<String, String> classes = new HashMap<>(), back = new HashMap<>(), members = new HashMap<>();

    private NeighbourNames(String id, String baseId) {
        this.id = id;
        this.base = NotchNames.get(baseId);
        this.version = baseId.equals("1.4.7") ? LegacyVersion.V1_4_7 : LegacyVersion.V1_5_2;
    }

    /** The table of a neighbour, or null when this build carries none. */
    static synchronized NeighbourNames get(String neighbour, String baseId) {
        NeighbourNames known = TABLES.get(neighbour);
        if (known != null) return known;
        try (InputStream in = NeighbourNames.class.getClassLoader().getResourceAsStream(NeighbourMappings.resource(neighbour))) {
            if (in == null) return null;
            NeighbourNames n = parse(neighbour, baseId, new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
            TABLES.put(neighbour, n);
            return n;
        } catch (IOException e) {
            throw new IllegalStateException("Corrupt " + NeighbourMappings.resource(neighbour), e);
        }
    }

    static NeighbourNames parse(String neighbour, String baseId, BufferedReader in) throws IOException {
        NeighbourNames n = new NeighbourNames(neighbour, baseId);
        for (String line = in.readLine(); line != null; line = in.readLine()) {
            String[] p = line.split("\t");
            switch (p[0]) {
                case "C" -> {
                    n.classes.put(p[1], p[2]);
                    n.back.put(p[2], p[1]);
                }
                case "F" -> n.members.put(p[1] + "." + p[2], p[3]);
                case "M" -> n.members.put(p[1] + "." + p[2] + p[3], p[4]);
                default -> { }
            }
        }
        return n;
    }

    /** The neighbour whose names explain the jar better than those of the release it is read as, or null (also when the build has no table). */
    public static String pick(ZipFile zip, String baseId) {
        Map<String, String[]> supers = null;
        Set<String[]> refs = null;
        for (String neighbour : NEIGHBOURS.getOrDefault(baseId, List.of())) {
            NeighbourNames n = get(neighbour, baseId);
            if (n == null) continue;
            if (refs == null) {
                supers = new HashMap<>();
                refs = references(zip, supers);
            }
            if (n.better(refs, supers)) return neighbour;
        }
        return null;
    }

    /** Share of the references to the game's classes that must resolve in the neighbour: a jar of a third release matches a few by chance. */
    private static final double MIN_SHARE = 0.6;
    /** Fewer references to game classes say nothing (as in Mc125Jars): 10 of a 1.2.5 recipe mod fit 1.4.5 by chance. */
    private static final int MIN_REFS = 15;

    /**
     * How a jar's references resolve: {@code gained} only in the neighbour, {@code lost} only in the supported release; {@code resolved} of the {@code game} references to game
     * classes resolve in the neighbour. {@code otherKind} lists the fields the supported release has under that letter with a type the reference can never link to.
     */
    record Score(int gained, int lost, int game, int resolved, List<String> otherKind) {
        double share() {
            return game == 0 ? 0 : (double) resolved / game;
        }

        boolean better() {
            return gained > 0 && lost == 0 && game >= MIN_REFS && resolved >= MIN_SHARE * game;
        }
    }

    /** True when some reference resolves only in the neighbour, every one the supported release's names resolve is resolved in the neighbour too, and those are most of the jar's. */
    boolean better(Set<String[]> refs, Map<String, String[]> supers) {
        return score(refs, supers).better();
    }

    Score score(Set<String[]> refs, Map<String, String[]> supers) {
        int gained = 0, lost = 0, game = 0, resolved = 0;
        List<String> otherKind = new ArrayList<>();
        for (String[] r : refs) {
            boolean method = r[2].startsWith("(");
            String here = method ? base.method(r[0], r[1], r[2], supers) : base.field(r[0], r[1], supers);
            String to = find(r[0], r[1], method ? r[2] : "", supers);
            boolean there = to != null && !unjoined(to);
            if (here != null && !there) {
                String kind = method ? null : otherKind(here, r[2], supers);
                if (kind == null) lost++;
                else otherKind.add(r[0] + "." + r[1] + ": " + kind);
            }
            if (there && here == null) gained++;
            if (supers.containsKey(r[0]) || r[0].indexOf('/') >= 0 && !classes.containsKey(r[0])) continue; // the mod's own and the API's classes
            game++;
            if (there) resolved++;
        }
        otherKind.sort(null);
        return new Score(gained, lost, game, resolved, otherKind);
    }

    /**
     * Both types, when the field the supported release has under a reference's letter can never be the one it means: a primitive against an object or array, or two unrelated game
     * classes (a 1.4.5 jar reads the dropped item's ItemStack {@code a}; in 1.4.7 that letter is its age, an int). Null when they are the same or related, or a type is not known.
     */
    private String otherKind(String srg, String desc, Map<String, String[]> supers) {
        LegacyFields.Field f = LegacyFields.bySrg(version, srg);
        if (f == null) return null;
        boolean primitive = desc.length() == 1;
        if (primitive != (f.desc().length() == 1)) return "the jar wants " + readable(desc, supers) + ", " + version.id() + " has " + f.desc() + " " + f.name();
        if (primitive || !desc.startsWith("L") || !f.desc().startsWith("L")) return null;
        String have = base.notchClass(type(f.desc()));
        // the letters of the reference's type, read in the supported release (where it would have to link) and in the neighbour (what the jar means)
        String asRead = type(desc), meant = classes.get(asRead);
        if (have == null || meant == null || base.supertypes(have) == null || supers.containsKey(asRead)) return null;
        if (base.supertypes(asRead) != null && related(asRead, have)) return null;
        if (base.supertypes(meant) == null || related(meant, have)) return null;
        return "the jar wants " + readable(desc, supers) + ", " + version.id() + " has " + f.desc() + " " + f.name();
    }

    private static String type(String desc) {
        return desc.substring(1, desc.length() - 1);
    }

    private String readable(String desc, Map<String, String[]> supers) {
        if (!desc.endsWith(";")) return desc;
        int l = desc.indexOf('L');
        String cls = desc.substring(l + 1, desc.length() - 1), in = supers.containsKey(cls) ? null : classes.get(cls), mcp = in == null ? null : base.mcpClass(in);
        return mcp == null ? desc : desc.substring(0, l + 1) + mcp + ";";
    }

    private boolean related(String a, String b) {
        return isA(a, b, 0) || isA(b, a, 0);
    }

    /** Whether game class {@code a} is {@code b} or below it; yes too when a supertype outside the table (not the JDK's) leaves it open. */
    private boolean isA(String a, String b, int depth) {
        if (a.equals(b)) return true;
        String[] up = base.supertypes(a);
        if (up == null) return !a.startsWith("java/"); // not known: cannot be ruled out
        if (depth > 24) return true;
        for (String s : up) if (s != null && isA(s, b, depth + 1)) return true;
        return false;
    }

    /** {owner, name, descriptor} of the jar's references to members with an obfuscated name; {@code supers} gets the jar's hierarchy. */
    static Set<String[]> references(ZipFile zip, Map<String, String[]> supers) {
        Map<String, String[]> refs = new HashMap<>();
        for (var en = zip.entries(); en.hasMoreElements(); ) {
            ZipEntry e = en.nextElement();
            if (e.isDirectory() || !e.getName().endsWith(".class")) continue;
            try (InputStream in = zip.getInputStream(e)) {
                read(new ClassReader(in), supers, refs);
            } catch (IOException | RuntimeException ex) {
                // reported when the jar is translated
            }
        }
        return new HashSet<>(refs.values());
    }

    private static void read(ClassReader r, Map<String, String[]> supers, Map<String, String[]> refs) {
        supers.put(r.getClassName(), supersOf(r));
        r.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int op, String owner, String n, String d, boolean itf) {
                        add(owner, n, d);
                    }

                    @Override
                    public void visitFieldInsn(int op, String owner, String n, String d) {
                        add(owner, n, d);
                    }

                    private void add(String owner, String n, String d) {
                        if (n.length() <= 3 && !owner.startsWith("[")) refs.put(owner + "." + n + d, new String[] {owner, n, d});
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
    }

    private static String[] supersOf(ClassReader r) {
        List<String> all = new ArrayList<>();
        if (r.getSuperName() != null) all.add(r.getSuperName());
        all.addAll(List.of(r.getInterfaces()));
        return all.toArray(String[]::new);
    }

    private static boolean unjoined(String name) {
        return name.startsWith("func_") || name.startsWith("field_");
    }

    /** The supported release's name of a member ({@code desc} empty for a field) seen from {@code owner}, over the jar's classes and then the game's hierarchy; null when it is no game member. */
    private String find(String owner, String name, String desc, Map<String, String[]> supers) {
        List<String> queue = new ArrayList<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < queue.size() && i < 64; i++) {
            String cls = queue.get(i); // a name of the neighbour, or "=" and a name of the supported release for a class only that one has
            if (!seen.add(cls)) continue;
            String[] mine = supers.get(cls);
            if (mine != null) {
                queue.addAll(List.of(mine));
                continue;
            }
            boolean onlyBase = cls.startsWith("=");
            if (!onlyBase) {
                String hit = members.get(cls + "." + name + desc);
                if (hit != null) return hit;
            }
            String inBase = onlyBase ? cls.substring(1) : classes.get(cls);
            String[] up = inBase != null ? base.supertypes(inBase) : base.apiSupertypes(cls);
            if (up == null) continue;
            for (String s : up) if (s != null) queue.add(back.containsKey(s) ? back.get(s) : "=" + s);
        }
        return null;
    }

    /** Renames the classes of a jar in place; returns the report note. */
    public static String apply(String neighbour, String baseId, Map<String, byte[]> jar) {
        NeighbourNames n = get(neighbour, baseId);
        if (n == null) throw new IllegalStateException("this build has no Minecraft " + neighbour + " name table");
        return n.rename(jar, baseId);
    }

    String rename(Map<String, byte[]> jar, String baseId) {
        Map<String, String[]> supers = new HashMap<>(), refs = new HashMap<>();
        for (byte[] b : jar.values()) read(new ClassReader(b), supers, refs);
        List<String> otherKind = score(new HashSet<>(refs.values()), supers).otherKind();
        Remapper names = new Remapper() {
            @Override
            public String map(String cls) {
                return supers.containsKey(cls) ? cls : classes.getOrDefault(cls, cls);
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                String to = name.startsWith("<") ? null : find(owner, name, desc, supers);
                return to == null ? name : to;
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                String to = find(owner, name, "", supers);
                return to == null ? name : to;
            }
        };
        jar.replaceAll((name, bytes) -> {
            ClassWriter cw = new ClassWriter(0);
            new ClassReader(bytes).accept(new ClassRemapper(cw, names), 0);
            return cw.toByteArray();
        });
        return "Minecraft " + id + " names rewritten to " + baseId + "'s in " + jar.size() + " class(es)"
                + (otherKind.isEmpty() ? "" : "; under the letter of a field it reads, " + baseId + " has one it could never link to: " + String.join(", ", otherKind));
    }
}
