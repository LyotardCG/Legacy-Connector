package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;

/**
 * Reflection on a class of the layer loads every type its signatures name ({@code getMethod} and {@code getMethods}: of all public methods), and a dedicated
 * server refuses the client's classes: one client type in a class the layer looks something up in fails a lookup that has nothing to do with it.
 */
class ServerReflection1201Test {
    private static final String LAYER = "org.kylebeep.legacyconnector.";

    private static boolean clientName(String internal) {
        return internal.startsWith("net/minecraft/client/") || internal.startsWith("com/mojang/blaze3d/") || internal.startsWith("com/mojang/realmsclient/")
                || internal.startsWith("net/neoforged/neoforge/client/");
    }

    /** The layer's classes as a dedicated server has them: a client class is refused. */
    private static final class ServerLoader extends ClassLoader {
        ServerLoader() {
            super(ServerReflection1201Test.class.getClassLoader());
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (clientName(name.replace('.', '/'))) throw new IllegalStateException("Attempted to load class " + name + " for invalid dist DEDICATED_SERVER");
            if (!name.startsWith(LAYER)) return super.loadClass(name, resolve);
            synchronized (getClassLoadingLock(name)) {
                Class<?> c = findLoadedClass(name);
                if (c != null) return c;
                try (InputStream in = getParent().getResourceAsStream(name.replace('.', '/') + ".class")) {
                    if (in == null) throw new ClassNotFoundException(name);
                    byte[] b = in.readAllBytes();
                    return defineClass(name, b, 0, b.length);
                } catch (IOException e) {
                    throw new ClassNotFoundException(name, e);
                }
            }
        }
    }

    @Test
    void everyAccessRowOfAServerFieldFindsItsHelperOnAServer() throws Exception {
        Method helper = new ServerLoader().loadClass(FieldAccessRows1201.class.getName())
                .getDeclaredMethod("helper", String.class, String.class, String.class, String.class, int.class);
        helper.setAccessible(true);
        Set<String> failed = new TreeSet<>();
        int checked = 0;
        for (FieldAccessRows1201.Row[] staged : FieldAccessRows1201.rows().values()) {
            for (FieldAccessRows1201.Row row : staged) {
                if (row == null || client(row.owner())) continue;   // a server has no such class to ask
                for (boolean read : new boolean[] {true, false}) {
                    String cls = read ? row.getterClass() : row.setterClass(), name = read ? row.getter() : row.setter(), desc = read ? row.getterDesc() : row.setterDesc();
                    if (name == null) continue;
                    MethodHandle here = FieldAccessRows1201.helper(row.owner(), cls, name, desc, read ? 0 : 1);
                    if (here == null || namesClient(here.type())) continue;
                    checked++;
                    try {
                        if (helper.invoke(null, row.owner(), cls, name, desc, read ? 0 : 1) == null) failed.add(cls + "." + name);
                    } catch (java.lang.reflect.InvocationTargetException e) {
                        failed.add(cls + "." + name + ": " + e.getCause());
                    }
                }
            }
        }
        assertEquals(Set.of(), failed);
        assertTrue(checked > 100, "only " + checked + " rows checked");
        assertNotNull(helper.invoke(null, "net/minecraft/world/item/crafting/RecipeManager", Round6Compat.class.getName(), "recipes", null, 0));
    }

    private static boolean namesClient(MethodType type) throws IOException {
        for (Class<?> c : type.wrap().parameterList()) if (client(Type.getInternalName(c))) return true;
        return client(Type.getInternalName(type.wrap().returnType()));
    }

    /** Whether loading the class loads one of the client: itself, or a super type (of the layer's classes). */
    private static boolean client(String internal) throws IOException {
        while (internal.startsWith("[")) internal = internal.substring(1);
        if (internal.endsWith(";")) internal = internal.substring(1, internal.length() - 1);
        if (clientName(internal) || internal.startsWith("legacyconnector/") && internal.contains("/client/")) return true;
        if (!internal.startsWith("org/kylebeep/legacyconnector/")) return false;
        ClassNode node = read(internal);
        if (node == null) return false;
        if (node.superName != null && client(node.superName)) return true;
        for (String itf : node.interfaces) if (client(itf)) return true;
        return false;
    }

    private static ClassNode read(String internal) throws IOException {
        try (InputStream in = ServerReflection1201Test.class.getClassLoader().getResourceAsStream(internal + ".class")) {
            if (in == null) return null;
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }

    private static final Pattern LOOKUP = Pattern.compile("(?<![\\w.])([A-Z]\\w*)\\.class\\s*\\.(get(?:Declared)?(?:Methods?|Fields?))\\(");

    /** Every {@code X.class.getMethod(...)} and the like in the in-place versions' code whose X is a class of the layer in the same file or package. */
    @Test
    void classesTheLayerLooksUpItselfNameNoClientType() throws IOException {
        Map<String, Set<String>> bad = new TreeMap<>();
        Set<String> seen = new TreeSet<>();
        Path root = Path.of("src/main/java");
        for (String dir : List.of("v1_13_2", "v1_14_4", "v1_15_2", "v1_16_5", "v1_17_1", "v1_18_2", "v1_19_2", "v1_20_1")) {
            Path base = root.resolve("org/kylebeep/legacyconnector").resolve(dir);
            if (!Files.isDirectory(base)) continue;
            try (Stream<Path> files = Files.walk(base)) {
                for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                    String own = root.relativize(p.getParent()).toString().replace('\\', '/') + "/";
                    if (own.contains("/client/") || own.contains("/compat/")) continue;   // code only a client or an optional mod reaches
                    Matcher m = LOOKUP.matcher(Files.readString(p));
                    while (m.find()) {
                        ClassNode node = read(own + m.group(1));
                        if (node == null || client(own + m.group(1))) continue;
                        seen.add(node.name);
                        Set<String> types = clientTypes(node, m.group(2));
                        if (!types.isEmpty()) bad.computeIfAbsent(node.name + " " + m.group(2), k -> new TreeSet<>()).addAll(types);
                    }
                }
            }
        }
        assertEquals(Map.of(), bad, "a dedicated server cannot answer these lookups: move the members with client types into a class of their own");
        assertTrue(seen.contains("org/kylebeep/legacyconnector/v1_20_1/migrate/ReflectiveAdapters1201"), "lookups found: " + seen);
    }

    private static Set<String> clientTypes(ClassNode node, String lookup) throws IOException {
        boolean declared = lookup.contains("Declared");
        Set<String> out = new TreeSet<>();
        if (lookup.contains("Method")) {
            for (var m : node.methods) {
                if (!declared && (m.access & Opcodes.ACC_PUBLIC) == 0) continue;
                for (Type t : Type.getArgumentTypes(m.desc)) if (client(t.getInternalName())) out.add(m.name + m.desc);
                if (client(Type.getReturnType(m.desc).getInternalName())) out.add(m.name + m.desc);
            }
        } else {
            for (var f : node.fields) if ((declared || (f.access & Opcodes.ACC_PUBLIC) != 0) && client(Type.getType(f.desc).getInternalName())) out.add(f.name + " " + f.desc);
        }
        return out;
    }
}
