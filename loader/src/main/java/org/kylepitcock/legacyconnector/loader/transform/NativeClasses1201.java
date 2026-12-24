package org.kylepitcock.legacyconnector.loader.transform;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Classes of the NATIVE 1.21.1 mod jars of the mods folder (libraries a translated 1.20.1 mod runs against: Architectury, Curios, GeckoLib...). The migration
 * tables only know Minecraft and NeoForge; where a rewrite depends on what such a library declares today (the parameter types of a functional interface a
 * mod's lambda implements, or the Minecraft class above a library base class a mod extends), the class is read from its jar here. Only the supertypes and
 * method names and descriptors are kept; nothing is loaded or initialised.
 */
public final class NativeClasses1201 {
    private NativeClasses1201() {}

    /** What a native jar says about one of its classes: direct supertypes (super class first) and declared {@code name + descriptor}. */
    public record Info(List<String> supers, Set<String> methods, boolean isInterface, Set<String> fields, Set<String> statics, Set<String> hidden) {
        public Info(List<String> supers, Set<String> methods) {
            this(supers, methods, false);
        }

        public Info(List<String> supers, Set<String> methods, boolean isInterface) {
            this(supers, methods, isInterface, null, Set.of(), Set.of());
        }

        /** True when the class declares {@code name + desc} as a method another class may call (not private, package-private, synthetic or a bridge). */
        public boolean callable(String key) {
            return methods.contains(key) && !hidden.contains(key);
        }
    }

    private static volatile List<Path> jars = List.of();
    private static volatile Map<String, Path> index;
    private static final Map<String, Info> CLASSES = new ConcurrentHashMap<>();

    /** The native mod jars of the mods folder (set once per launch by the locator, before any jar is translated). */
    public static void setJars(List<Path> nativeJars) {
        synchronized (NativeClasses1201.class) {
            jars = List.copyOf(nativeJars);
            index = null;
            deepClasses = null;
            deepPackages = null;
            deepRoots = null;
            deepPackages4 = null;
            deepBySimple = null;
            CLASSES.clear();
        }
    }

    /** Names and sizes of the jars: part of the translation cache key, because a rewrite can depend on a library class. */
    public static String fingerprint() {
        List<String> out = new ArrayList<>();
        for (Path jar : jars) {
            try {
                out.add(jar.getFileName() + ":" + Files.size(jar));
            } catch (IOException e) {
                out.add(String.valueOf(jar.getFileName()));
            }
        }
        Collections.sort(out);
        return String.join(",", out);
    }

    private static Map<String, Path> index() {
        Map<String, Path> i = index;
        if (i != null) return i;
        synchronized (NativeClasses1201.class) {
            if (index != null) return index;
            Map<String, Path> map = new HashMap<>();
            for (Path jar : jars) {
                try (ZipFile zip = new ZipFile(jar.toFile())) {
                    for (var en = zip.entries(); en.hasMoreElements(); ) {
                        String n = en.nextElement().getName();
                        if (n.endsWith(".class") && !n.startsWith("META-INF/")) map.putIfAbsent(n.substring(0, n.length() - 6), jar);
                    }
                } catch (IOException | RuntimeException ignored) {
                    // an unreadable jar is FML's to report
                }
            }
            return index = map;
        }
    }

    /**
     * A package of {@code packages} (internal names, {@code net/foo/bar}) that a top-level native jar of the mods folder also holds, or null. Two modules
     * cannot export one package: a legacy jar holding such a package next to the native one fails the module layer before any mod loads.
     */
    public static String sharedPackage(Collection<String> packages) {
        Set<String> nativePackages = new HashSet<>();
        for (String name : index().keySet()) {
            int at = name.lastIndexOf('/');
            if (at > 0) nativePackages.add(name.substring(0, at));
        }
        for (String p : new java.util.TreeSet<>(packages)) if (nativePackages.contains(p)) return p;
        return null;
    }

    /** The class as its native jar declares it, or null when no native jar of the set holds it. */
    public static Info info(String internalName) {
        Info i = info0(internalName);
        if (TranslationDeps.active()) TranslationDeps.record("native-info", internalName, () -> infoAnswer(i));
        return i;
    }

    /** The answer a translation's dependency file keeps for {@link #info} (see {@link TranslationDeps}). */
    public static String infoAnswer(Info i) {
        if (i == null) return "-";
        List<String> m = new ArrayList<>(i.methods());
        Collections.sort(m);
        // fields, static members and access too: the soft link's call adapter judges by them
        List<String> extra = new ArrayList<>();
        if (i.fields() != null) extra.addAll(i.fields());
        for (String k : i.statics()) extra.add("!" + k);
        for (String k : i.hidden()) extra.add("-" + k);
        Collections.sort(extra);
        return Integer.toHexString((String.join(",", i.supers()) + "|" + String.join(",", m) + (i.isInterface() ? "|I" : "") + "|" + String.join(",", extra)).hashCode()) + ":" + i.supers().size() + ":" + m.size();
    }

    /** The current answer to a recorded question of kind {@code native-info}, {@code native-presence} or {@code native-libpkg}; null for another kind. */
    public static String answer(String kind, String internalName) {
        return switch (kind) {
            case "native-info" -> infoAnswer(info0(internalName));
            case "native-presence" -> String.valueOf(presence0(internalName));
            case "native-libpkg" -> String.valueOf(inLibraryPackage0(internalName));
            case "native-moved" -> String.valueOf(moved0(internalName));
            default -> null;
        };
    }

    private static Info info0(String internalName) {
        Info known = CLASSES.get(internalName);
        if (known != null) return known;
        if (jars.isEmpty()) return null;
        Path jar = index().get(internalName);
        if (jar == null) return null;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry e = zip.getEntry(internalName + ".class");
            if (e == null) return null;
            List<String> supers = new ArrayList<>(3);
            Set<String> methods = new HashSet<>(), fields = new HashSet<>(), statics = new HashSet<>(), hidden = new HashSet<>();
            boolean[] iface = {false};
            try (InputStream in = zip.getInputStream(e)) {
                new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                        iface[0] = (access & Opcodes.ACC_INTERFACE) != 0;
                        if (superName != null) supers.add(superName);
                        if (interfaces != null) Collections.addAll(supers, interfaces);
                    }

                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                        methods.add(name + descriptor);
                        note(access, name + descriptor);
                        return null;
                    }

                    @Override
                    public org.objectweb.asm.FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                        fields.add(name + ":" + descriptor);
                        note(access, name + ":" + descriptor);
                        return null;
                    }

                    private void note(int access, String key) {
                        if ((access & Opcodes.ACC_STATIC) != 0) statics.add(key);
                        if ((access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) == 0 || (access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) hidden.add(key);
                    }
                }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            }
            Info info = new Info(List.copyOf(supers), Set.copyOf(methods), iface[0], Set.copyOf(fields), Set.copyOf(statics), Set.copyOf(hidden));
            CLASSES.put(internalName, info);
            return info;
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }

    /** {@code name + descriptor} of the methods the class declares, or null when no native jar of the set holds it. */
    public static Set<String> methods(String internalName) {
        Info i = info(internalName); // recorded by info
        return i == null ? null : i.methods();
    }

    private static volatile Set<String> deepClasses;
    private static volatile Set<String> deepPackages;
    private static volatile Set<String> deepPackages4;
    /**
     * First package segments a native jar owns as a library root: it has a class in a package shallower than three segments under it ({@code appeng/core/AppEng}:
     * AE2 keeps its packages two deep, so {@link #packagePrefix} never covers them). Domain-style roots ({@code com}, {@code net}, {@code org}...) do not count:
     * a shallow class there ({@code org/json/JSONObject} in a nested jar) says nothing about the rest of the root.
     */
    private static volatile Set<String> deepRoots;

    private static void deepIndex() {
        if (deepClasses != null) return;
        synchronized (NativeClasses1201.class) {
            if (deepClasses != null) return;
            Set<String> classes = new HashSet<>(), packages = new HashSet<>(), packages4 = new HashSet<>(), roots = new HashSet<>();
            for (Path jar : jars) {
                try (ZipFile zip = new ZipFile(jar.toFile())) {
                    for (var en = zip.entries(); en.hasMoreElements(); ) {
                        ZipEntry e = en.nextElement();
                        String n = e.getName();
                        if (n.endsWith(".class") && !n.startsWith("META-INF/")) addDeep(n, classes, packages, packages4, roots);
                        else if (n.startsWith("META-INF/jarjar/") && n.endsWith(".jar")) {
                            try (var zin = new java.util.zip.ZipInputStream(zip.getInputStream(e))) {
                                for (ZipEntry ne; (ne = zin.getNextEntry()) != null; ) {
                                    if (ne.getName().endsWith(".class") && !ne.getName().startsWith("META-INF/")) addDeep(ne.getName(), classes, packages, packages4, roots);
                                }
                            }
                        }
                    }
                } catch (IOException | RuntimeException ignored) {
                    // an unreadable jar is FML's to report
                }
            }
            deepPackages = packages;
            deepPackages4 = packages4;
            deepRoots = roots;
            deepClasses = classes;
        }
    }

    private static void addDeep(String entry, Set<String> classes, Set<String> packages, Set<String> packages4, Set<String> roots) {
        String name = entry.substring(0, entry.length() - 6);
        classes.add(name);
        String pkg = packagePrefix(name);
        if (pkg != null) packages.add(pkg);
        else {
            String root = libraryRoot(name);
            if (root != null) roots.add(root);
        }
        String pkg4 = packagePrefix(name, 4);
        if (pkg4 != null) packages4.add(pkg4);
    }

    /** The first {@code segments} package segments of a class name, or null for a class in a shallower package. */
    static String packagePrefix(String internalName, int segments) {
        int at = -1;
        for (int i = 0; i < segments; i++) {
            at = internalName.indexOf('/', at + 1);
            if (at < 0) return null;
        }
        return internalName.substring(0, at);
    }

    /**
     * Whether a class sits in a package of an installed native library, judged one segment deeper than {@link #presence}: a class of a package with four or more
     * segments must share its first four with a native class ({@code net/blay09/mods/balm} does not cover {@code net/blay09/mods/waystones}, nor
     * {@code dev/latvian/mods/rhino} {@code dev/latvian/mods/kubejs}: one author's mods share three segments). A shallower class falls back to {@link #presence}.
     */
    public static boolean inLibraryPackage(String internalName) {
        boolean r = inLibraryPackage0(internalName);
        if (TranslationDeps.active()) TranslationDeps.record("native-libpkg", internalName, () -> String.valueOf(r));
        return r;
    }

    private static boolean inLibraryPackage0(String internalName) {
        if (jars.isEmpty()) return false;
        deepIndex();
        if (deepClasses.contains(internalName)) return true;
        if (platformHas(internalName)) return false;
        String pkg4 = packagePrefix(internalName, 4);
        if (pkg4 != null) return deepPackages4.contains(pkg4);
        return presence0(internalName) != null;
    }

    private static final Map<String, Boolean> PLATFORM = new ConcurrentHashMap<>();

    /** Whether the loader's own class path (the platform's libraries) has the class: such a class is never judged by a native jar's bundled copy. */
    static boolean platformHas(String internalName) {
        if (internalName.startsWith("net/minecraft/") || internalName.startsWith("com/mojang/")) return false; // judged by the member index
        return PLATFORM.computeIfAbsent(internalName, n -> {
            ClassLoader cl = NativeClasses1201.class.getClassLoader();
            return cl != null && cl.getResource(n + ".class") != null;
        });
    }

    /** The first three package segments ({@code fuzs/puzzleslib/api}), or null for a class in a shallower package. */
    static String packagePrefix(String internalName) {
        int a = internalName.indexOf('/');
        int b = a < 0 ? -1 : internalName.indexOf('/', a + 1);
        int c = b < 0 ? -1 : internalName.indexOf('/', b + 1);
        return c < 0 ? null : internalName.substring(0, c);
    }

    /**
     * Whether a class exists in the native mod jars (jar-in-jar included): TRUE or FALSE when the class sits in a package of a library that is installed (its
     * first three package segments hold some class of a native jar), null when no native jar covers that package, so nothing is known about it.
     */
    public static Boolean presence(String internalName) {
        Boolean r = presence0(internalName);
        if (TranslationDeps.active()) TranslationDeps.record("native-presence", internalName, () -> String.valueOf(r));
        return r;
    }

    private static Boolean presence0(String internalName) {
        if (jars.isEmpty()) return null;
        deepIndex();
        if (deepClasses.contains(internalName)) return Boolean.TRUE;
        // a library the platform itself ships (Apache Commons, Guava...) is there whatever a native jar bundles of it: Iris carries commons-collections4
        // in a nested jar, which made org/apache/commons a "native" package and every commons-lang3 class absent, stubbed to throw
        if (platformHas(internalName)) return Boolean.TRUE;
        String pkg = packagePrefix(internalName);
        if (pkg != null) {
            if (deepPackages.contains(pkg)) return Boolean.FALSE;
            // a package the native library dropped under a root it owns (appeng/helpers/iface/PatternProviderLogic: AE2 19 moved it to
            // appeng/helpers/patternprovider): missing too, as a shallow class of that root is
            String root = ownRoot(internalName);
            return root != null && deepRoots.contains(root) ? Boolean.FALSE : null;
        }
        // a class in a shallow package (appeng/capabilities/Capabilities) is judged by the library root it sits under
        String root = libraryRoot(internalName);
        return root != null && deepRoots.contains(root) ? Boolean.FALSE : null;
    }

    private static final Set<String> DOMAIN_ROOTS = Set.of("java", "javax", "jdk", "sun", "kotlin", "scala", "info", "team", "mods", "games");

    /** The first package segment of a class when it can be a library's own root (not a domain such as com, net, org, io, dev), at any depth. */
    static String ownRoot(String internalName) {
        int a = internalName.indexOf('/');
        if (a < 0) return null;
        String root = internalName.substring(0, a);
        return root.length() > 3 && !DOMAIN_ROOTS.contains(root) ? root : null;
    }

    /** The first package segment of a class in a package shallower than three segments, when it can be a library's own root (not a domain such as com, net, org, io, dev). */
    static String libraryRoot(String internalName) {
        int a = internalName.indexOf('/');
        if (a < 0 || packagePrefix(internalName) != null) return null;
        String root = internalName.substring(0, a);
        return root.length() > 3 && !DOMAIN_ROOTS.contains(root) ? root : null;
    }

    private static volatile Map<String, List<String>> deepBySimple;

    /**
     * Where the native build keeps a class it no longer has under that name: a class absent from the native jars ({@link #presence} FALSE) whose simple name
     * (inner classes included, {@code Materials$ANArmorMaterial}) is declared by exactly one native class under the same first three package segments, the
     * same library's own packages ({@code com/hollingsworth/arsnouveau}: Ars Nouveau 5 moved {@code api/perk/ArmorPerkHolder} to
     * {@code common/items/data/ArmorPerkHolder}). Null when the class is present, its package is unknown, or the name is missing or ambiguous there.
     */
    public static String moved(String internalName) {
        String r = moved0(internalName);
        if (TranslationDeps.active()) TranslationDeps.record("native-moved", internalName, () -> String.valueOf(r));
        return r;
    }

    private static String moved0(String internalName) {
        if (!Boolean.FALSE.equals(presence0(internalName))) return null;
        String pkg = packagePrefix(internalName);
        Map<String, List<String>> by = deepBySimple;
        if (by == null) {
            synchronized (NativeClasses1201.class) {
                if (deepBySimple == null) {
                    Map<String, List<String>> map = new HashMap<>();
                    for (String c : deepClasses) {
                        String p = packagePrefix(c);
                        if (p != null) map.computeIfAbsent(p + "|" + c.substring(c.lastIndexOf('/') + 1), k -> new ArrayList<>(1)).add(c);
                    }
                    deepBySimple = map;
                }
                by = deepBySimple;
            }
        }
        List<String> found = by.get(pkg + "|" + internalName.substring(internalName.lastIndexOf('/') + 1));
        return found != null && found.size() == 1 ? found.get(0) : null;
    }
}
