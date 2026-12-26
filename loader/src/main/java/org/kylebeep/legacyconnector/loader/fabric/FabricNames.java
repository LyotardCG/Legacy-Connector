package org.kylebeep.legacyconnector.loader.fabric;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The name step of a Fabric mod: intermediary names to Mojang names in classes, member references, descriptors, annotation and constant strings, and access
 * wideners. The refmap is written INTO the mixin annotations (each selector becomes what the refmap says for it) and then not needed any more: the
 * annotation strings themselves are Yarn or Mojang development names that only the refmap resolves.
 */
final class FabricNames extends Remapper {
    private static final Pattern CLASS = Pattern.compile("net([./])minecraft\\1class_\\d+(?:\\$[A-Za-z0-9_]+)*");
    private static final Pattern MEMBER = Pattern.compile("(?<![A-Za-z0-9_])((?:method|field|comp)_\\d+)(?![A-Za-z0-9_])(?=(\\([^)\\s]*\\)\\[*(?:L[^;\\s]+;|[A-Z])|:\\[*(?:L[^;\\s]+;|[A-Z]))?)");
    private static final Pattern ID = Pattern.compile("(?:method|field|comp)_\\d+");
    /** {@code Lowner;name(desc)ret}, {@code Lowner;name:desc} and their parts, as Mixin reads a member. */
    private static final Pattern SELECTOR = Pattern.compile("^(?:L[^;]+;)?([^(:;\\s]+)(?:[(:].*)?$");
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/", EXTRAS = "Lcom/llamalad7/mixinextras/";
    static final String ACCESSOR = MIXIN + "gen/Accessor;", INVOKER = MIXIN + "gen/Invoker;";

    /** {@code owner.name} of a method of Fabric API's own accessor mixins to its name in Forgified Fabric API (api-accessors.tsv). */
    private static final Map<String, String> API_ACCESSORS = new HashMap<>();
    /** Types of Fabric API that are gone in 1.21.1 to the layer's own, and of Mod Menu's old package to its new one (api-classes.tsv). */
    private static final Map<String, String> API_CLASSES = new HashMap<>();

    static {
        for (String[] p : rows("api-accessors.tsv")) API_ACCESSORS.put(p[0] + "." + p[1], p[2]);
        for (String[] p : rows("api-classes.tsv")) API_CLASSES.put(p[0], p[1]);
    }

    private static List<String[]> rows(String file) {
        try (InputStream in = FabricNames.class.getClassLoader().getResourceAsStream("legacyconnector/fabric/" + file)) {
            if (in == null) throw new IllegalStateException(file + " is missing");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank() && !l.startsWith("#")).map(l -> l.split("\t")).toList();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private final FabricNameTable table;
    /** Mixin class (internal name) to its refmap entries. */
    private final Map<String, Map<String, String>> refmap = new HashMap<>();

    FabricNames(FabricNameTable table) {
        super(org.objectweb.asm.Opcodes.ASM9);
        this.table = table;
    }

    // ---- refmaps ----------------------------------------------------------------------------------------------------------------

    /** Adds a refmap file; its values are intermediary names. */
    void addRefmap(JsonObject json) {
        JsonObject m = json.has("mappings") && json.get("mappings").isJsonObject() ? json.getAsJsonObject("mappings") : new JsonObject();
        if (m.isEmpty() && json.has("data") && json.get("data").isJsonObject()) {
            JsonElement named = json.getAsJsonObject("data").get("named:intermediary");
            if (named != null && named.isJsonObject()) m = named.getAsJsonObject();
        }
        for (var c : m.entrySet()) {
            if (!c.getValue().isJsonObject()) continue;
            Map<String, String> entries = refmap.computeIfAbsent(c.getKey(), k -> new HashMap<>());
            for (var e : c.getValue().getAsJsonObject().entrySet()) if (e.getValue().isJsonPrimitive()) entries.putIfAbsent(e.getKey(), e.getValue().getAsString());
        }
    }

    private void inlineRefmap(ClassNode node) {
        Map<String, String> refs = refmap.getOrDefault(node.name, Map.of());
        for (AnnotationNode a : annotations(node.visibleAnnotations, node.invisibleAnnotations)) inline(a, refs);
        for (FieldNode f : node.fields) for (AnnotationNode a : annotations(f.visibleAnnotations, f.invisibleAnnotations)) inline(a, refs);
        for (MethodNode m : node.methods) {
            for (AnnotationNode a : annotations(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (a.desc.equals(ACCESSOR) || a.desc.equals(INVOKER)) nameAccessor(a, m, refs);
                else inline(a, refs);
            }
        }
    }

    private static List<AnnotationNode> annotations(List<AnnotationNode> a, List<AnnotationNode> b) {
        List<AnnotationNode> out = new ArrayList<>();
        if (a != null) out.addAll(a);
        if (b != null) out.addAll(b);
        out.removeIf(n -> !mixinAnnotation(n.desc));
        return out;
    }

    static boolean mixinAnnotation(String desc) {
        return desc.startsWith(MIXIN) || desc.startsWith(EXTRAS);
    }

    private static void inline(AnnotationNode a, Map<String, String> refs) {
        if (a.values == null) return;
        for (int i = 1; i < a.values.size(); i += 2) {
            Object v = a.values.get(i);
            if (v instanceof String s) a.values.set(i, resolve(s, refs));
            else if (v instanceof AnnotationNode n) inline(n, refs);
            else if (v instanceof List<?> l) {
                List<Object> out = new ArrayList<>(l.size());
                for (Object o : l) {
                    if (o instanceof AnnotationNode n) inline(n, refs);
                    out.add(o instanceof String s ? resolve(s, refs) : o);
                }
                a.values.set(i, out);
            }
        }
    }

    private static String resolve(String s, Map<String, String> refs) {
        String r = refs.get(s);
        return r != null ? r : refs.getOrDefault(s.replaceAll("\\s", ""), s);
    }

    /** {@code @Accessor}/{@code @Invoker}: the bare member name, written out also where Mixin would derive it from the method's (development) name. */
    private void nameAccessor(AnnotationNode a, MethodNode m, Map<String, String> refs) {
        if (a.values == null) a.values = new ArrayList<>();
        int at = -1;
        for (int i = 0; i + 1 < a.values.size(); i += 2) if ("value".equals(a.values.get(i))) at = i + 1;
        String said = at < 0 ? "" : String.valueOf(a.values.get(at));
        String asked = said.isEmpty() ? impliedName(m.name, a.desc.equals(INVOKER)) : said;
        if (asked == null) return;
        String r = resolve(asked, refs);
        if (r.equals(asked)) return; // the target is no Minecraft member, or the annotation already says the intermediary name
        r = text(r);
        Matcher s = SELECTOR.matcher(r);
        if (s.matches()) r = s.group(1);
        if (at >= 0) a.values.set(at, r);
        else {
            a.values.add("value");
            a.values.add(r);
        }
    }

    private static final Pattern ACCESSOR_NAME = Pattern.compile("^(?:get|set|is)(.+)$"), INVOKER_NAME = Pattern.compile("^(?:call|invoke|new|create)(.+)$");

    /** The name Mixin derives from an accessor method's own name: the prefix off, then a lower-case start unless the rest is all upper case. */
    static String impliedName(String method, boolean invoker) {
        method = method.substring(method.lastIndexOf('$') + 1);
        Matcher m = (invoker ? INVOKER_NAME : ACCESSOR_NAME).matcher(method);
        if (!m.matches()) return null;
        String rest = m.group(1);
        return rest.toUpperCase(java.util.Locale.ROOT).equals(rest) ? rest : Character.toLowerCase(rest.charAt(0)) + rest.substring(1);
    }

    // ---- names ------------------------------------------------------------------------------------------------------------------

    @Override
    public String map(String internalName) {
        String r = table.classes.get(internalName);
        if (r != null) return r;
        if ((r = API_CLASSES.get(internalName)) != null) return r;
        // an inner class the table does not know (added by another mod's generated code): below its outer class' name
        int dollar = internalName.startsWith("net/minecraft/class_") ? internalName.lastIndexOf('$') : -1;
        if (dollar < 0) return internalName;
        String outer = internalName.substring(0, dollar), mapped = map(outer);
        return mapped.equals(outer) ? internalName : mapped + internalName.substring(dollar);
    }

    String member(String name, String descriptor) {
        String r = table.member(name, descriptor);
        if (r != null) return r;
        // @Shadow(prefix = "shadow$"), @Implements(prefix = "mod$"): the prefix stays, the member after it is the game's
        int dollar = name.lastIndexOf('$');
        if (dollar > 0 && ID.matcher(name).region(dollar + 1, name.length()).matches()) {
            r = table.member(name.substring(dollar + 1), descriptor);
            if (r != null) return name.substring(0, dollar + 1) + r;
        }
        return name;
    }

    @Override
    public String mapMethodName(String owner, String name, String descriptor) {
        String api = API_ACCESSORS.get(owner + "." + name);
        return api != null ? api : member(name, descriptor);
    }

    @Override
    public String mapFieldName(String owner, String name, String descriptor) {
        return member(name, descriptor);
    }

    @Override
    public String mapRecordComponentName(String owner, String name, String descriptor) {
        return member(name, descriptor);
    }

    @Override
    public String mapInvokeDynamicMethodName(String name, String descriptor) {
        return member(name, null); // the descriptor is the call site's, not the method's
    }

    @Override
    public Object mapValue(Object value) {
        return value instanceof String s ? text(s) : super.mapValue(value);
    }

    /** A string constant: class names (dotted or slashed, alone or in a descriptor) and member ids in it. Reflection and {@code MappingResolver} use them. */
    String text(String s) {
        // members first: a descriptor behind one is still in the names the table has it by
        if (s.contains("method_") || s.contains("field_") || s.contains("comp_")) {
            s = MEMBER.matcher(s).replaceAll(m -> {
                String desc = m.group(2) == null ? null : m.group(2).startsWith(":") ? m.group(2).substring(1) : m.group(2);
                String r = table.member(m.group(1), desc);
                return Matcher.quoteReplacement(r != null ? r : m.group(1));
            });
        }
        if (s.contains("class_")) {
            s = CLASS.matcher(s).replaceAll(m -> {
                boolean dotted = m.group(1).equals(".");
                String mapped = map(m.group().replace('.', '/'));
                return Matcher.quoteReplacement(dotted ? mapped.replace('/', '.') : mapped);
            });
        }
        return s;
    }

    byte[] renameClass(byte[] data) {
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(node, 0);
        inlineRefmap(node);
        ClassWriter out = new ClassWriter(0);
        node.accept(new ClassRemapper(out, this));
        return out.toByteArray();
    }

    // ---- access wideners --------------------------------------------------------------------------------------------------------

    /**
     * An access widener as access transformer lines in Mojang names. {@code extendable} members become public instead of protected (a wider access is
     * harmless at run time); {@code accessible} methods stay overridable.
     */
    List<String> accessWidener(String text) {
        List<String> out = new ArrayList<>();
        for (String line : text.split("\\R")) {
            int hash = line.indexOf('#');
            String[] a = (hash < 0 ? line : line.substring(0, hash)).strip().split("\\s+");
            if (a.length < 3 || a[0].equals("accessWidener")) continue;
            String how = a[0].startsWith("transitive-") ? a[0].substring("transitive-".length()) : a[0];
            String access = switch (how) {
                case "accessible" -> "public";
                case "extendable", "mutable" -> "public-f";
                default -> null;
            };
            if (access == null) continue;
            String owner = map(a[2]).replace('/', '.');
            if (a[1].equals("class")) out.add(access + " " + owner);
            else if (a.length >= 5 && a[1].equals("field")) out.add(access + " " + owner + " " + member(a[3], a[4]));
            else if (a.length >= 5 && a[1].equals("method")) {
                out.add(access + " " + owner + " " + member(a[3], a[4]) + mapMethodDesc(a[4]));
                if (how.equals("extendable")) out.add("public-f " + owner); // the class itself must be open too
            }
        }
        return out.stream().distinct().toList();
    }
}
