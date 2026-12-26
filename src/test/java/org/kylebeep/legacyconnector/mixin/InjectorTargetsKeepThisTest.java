package org.kylebeep.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * An injector of the layer's own mixins (an {@code @Inject}, {@code @Redirect}, {@code @ModifyArg}... with an instance handler) makes the target
 * method load {@code this} from local 0 where it calls the handler. A compiled method that stores another value into local 0 (JEI 19.70's
 * {@code FluidHelper.getTooltip(List, FluidStack, TooltipFlag)}: {@code astore_0}) then fails verification, and the whole class with it: JEI did
 * not load at all. Such a target needs {@code @WrapMethod} (the body runs untouched in its own method) or an injector that does not use
 * {@code this}. This test reads every injector's target methods in the libraries it can find (the test class path: Minecraft, NeoForge; the jars
 * of {@code legacyconnector.mixinTargetLibs}: full JEI builds) and fails on one that writes local 0.
 */
class InjectorTargetsKeepThisTest {
    /** Injectors that put a call to an instance handler into the target's own body. {@code @WrapMethod} and {@code @Overwrite} do not. */
    static final Set<String> INJECTORS = Set.of(
            "Lorg/spongepowered/asm/mixin/injection/Inject;",
            "Lorg/spongepowered/asm/mixin/injection/Redirect;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyArg;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;",
            "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;",
            "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;",
            "Lcom/llamalad7/mixinextras/injector/ModifyReceiver;",
            "Lcom/llamalad7/mixinextras/injector/WrapWithCondition;",
            "Lcom/llamalad7/mixinextras/injector/v2/WrapWithCondition;",
            "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;");

    private static final List<ZipFile> LIBS = new ArrayList<>();

    @BeforeAll
    static void openLibs() throws IOException {
        String libs = org.kylebeep.legacyconnector.core.flags.Flags.MIXIN_TARGET_LIBS.get("");
        for (String p : libs.split(File.pathSeparator)) if (!p.isBlank() && new File(p).isFile()) LIBS.add(new ZipFile(p));
    }

    @AfterAll
    static void closeLibs() throws IOException {
        for (ZipFile z : LIBS) z.close();
    }

    @Test
    void noInjectorTargetsAMethodThatOverwritesThis() throws IOException {
        List<String> bad = new ArrayList<>();
        Set<String> checked = new TreeSet<>();
        for (String mixin : mixinClasses()) {
            ClassNode node = read(classBytes(mixin));
            if (node == null) continue;
            List<String> targets = targets(node);
            for (MethodNode handler : node.methods) {
                for (AnnotationNode a : annotations(handler)) {
                    if (!INJECTORS.contains(a.desc)) continue;
                    for (String selector : strings(value(a, "method"))) {
                        for (String target : targets) {
                            for (byte[] bytes : targetBytes(target)) {
                                ClassNode t = read(bytes);
                                checked.add(target);
                                for (MethodNode m : matching(t, selector)) {
                                    if (writesLocalZero(m)) bad.add(mixin + "." + handler.name + " -> " + target + "." + m.name + m.desc);
                                }
                            }
                        }
                    }
                }
            }
        }
        assertFalse(checked.isEmpty(), "no injector target could be read");
        assertTrue(bad.isEmpty(), "injectors into methods that store into local 0 (this) fail verification; use @WrapMethod: " + bad);
    }

    /** The check finds JEI 19.70's case: what c7a710744's TAIL {@code @Inject} hit. */
    @Test
    void jei1970FluidTooltipOverwritesThis() throws IOException {
        if (LIBS.isEmpty()) return;
        boolean any = false;
        for (byte[] bytes : targetBytes("mezz/jei/neoforge/platform/FluidHelper")) {
            for (MethodNode m : matching(read(bytes), "getTooltip(Ljava/util/List;Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/minecraft/world/item/TooltipFlag;)V")) {
                any |= writesLocalZero(m);
            }
        }
        assertTrue(any, "no full JEI build given whose FluidHelper.getTooltip reuses local 0 (19.70.0.469 does)");
    }

    private static boolean writesLocalZero(MethodNode m) {
        if ((m.access & Opcodes.ACC_STATIC) != 0 || m.instructions == null) return false;
        for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof VarInsnNode v && v.var == 0 && v.getOpcode() >= Opcodes.ISTORE && v.getOpcode() <= Opcodes.ASTORE) return true;
            if (insn instanceof IincInsnNode i && i.var == 0) return true;
        }
        return false;
    }

    /** Mixin's pattern selectors: {@code name=/regex/ desc=/regex/ owner=/regex/}, each part optional, a slash inside written {@code \\/}. */
    private static final java.util.regex.Pattern PART = java.util.regex.Pattern.compile("(name|desc|owner)\\s*=\\s*/((?:[^/\\\\]|\\\\.)*)/");

    private static List<MethodNode> matchingPattern(ClassNode t, String selector) {
        List<MethodNode> out = new ArrayList<>(t.methods);
        var part = PART.matcher(selector);
        while (part.find()) {
            String kind = part.group(1);
            var regex = java.util.regex.Pattern.compile(part.group(2));
            out.removeIf(m -> !regex.matcher(kind.equals("name") ? m.name : kind.equals("desc") ? m.desc : t.name).find());
        }
        return out;
    }

    @Test
    void patternSelectorsAreRead() {
        ClassNode t = new ClassNode();
        t.name = "a/B";
        t.methods.add(new MethodNode(Opcodes.ACC_STATIC, "lambda$x$4", "(Lnet/x/Event;)V", null, null));
        t.methods.add(new MethodNode(Opcodes.ACC_STATIC, "lambda$x$5", "(Lnet/x/Event;I)V", null, null));
        org.junit.jupiter.api.Assertions.assertEquals(List.of(t.methods.get(0)), matching(t, "desc=/^\\(Lnet\\/x\\/Event;\\)V$/"));
        org.junit.jupiter.api.Assertions.assertEquals(List.of(t.methods.get(1)), matching(t, "name=/^lambda/ desc=/I\\)V$/"));
        assertTrue(matching(t, "desc=/^\\(Lnet\\/y\\/Event;\\)V$/").isEmpty());
        assertTrue(matching(t, "owner=/^c\\/D$/").isEmpty());
    }

    static List<MethodNode> matching(ClassNode t, String selector) {
        String s = selector.trim();
        if (PART.matcher(s).lookingAt()) return matchingPattern(t, s);
        if (s.startsWith("L") && s.indexOf(';') > 0) s = s.substring(s.indexOf(';') + 1);
        int paren = s.indexOf('(');
        String name = paren < 0 ? s : s.substring(0, paren);
        String desc = paren < 0 ? null : s.substring(paren);
        boolean wildcard = name.endsWith("*");
        if (wildcard) name = name.substring(0, name.length() - 1);
        List<MethodNode> out = new ArrayList<>();
        for (MethodNode m : t.methods) {
            boolean nameOk = wildcard ? m.name.startsWith(name) : m.name.equals(name);
            if (nameOk && (desc == null || m.desc.equals(desc))) out.add(m);
        }
        return out;
    }

    static List<String> targets(ClassNode mixin) {
        List<String> out = new ArrayList<>();
        for (AnnotationNode a : annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations)) {
            if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) continue;
            Object types = value(a, "value");
            if (types instanceof List<?> l) for (Object o : l) if (o instanceof Type ty) out.add(ty.getInternalName());
            for (String s : strings(value(a, "targets"))) out.add(s.replace('.', '/'));
        }
        return out;
    }

    static List<AnnotationNode> annotations(MethodNode m) {
        return annotations(m.visibleAnnotations, m.invisibleAnnotations);
    }

    static List<AnnotationNode> annotations(List<AnnotationNode> a, List<AnnotationNode> b) {
        List<AnnotationNode> out = new ArrayList<>();
        if (a != null) out.addAll(a);
        if (b != null) out.addAll(b);
        return out;
    }

    static List<String> strings(Object v) {
        List<String> out = new ArrayList<>();
        if (v instanceof String s) out.add(s);
        else if (v instanceof List<?> l) for (Object o : l) if (o instanceof String s) out.add(s);
        return out;
    }

    static Object value(AnnotationNode a, String key) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    static ClassNode read(byte[] bytes) {
        if (bytes == null) return null;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_FRAMES);
        return node;
    }

    /** A target class's bytes from every library jar that has it (each JEI build), else from the test class path. */
    private static List<byte[]> targetBytes(String internalName) throws IOException {
        String entry = internalName + ".class";
        List<byte[]> out = new ArrayList<>();
        for (ZipFile z : LIBS) {
            ZipEntry e = z.getEntry(entry);
            if (e != null) try (InputStream in = z.getInputStream(e)) { out.add(in.readAllBytes()); }
        }
        if (out.isEmpty()) {
            byte[] b = classBytes(internalName);
            if (b != null) out.add(b);
        }
        return out;
    }

    static byte[] classBytes(String internalName) throws IOException {
        try (InputStream in = InjectorTargetsKeepThisTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
            return in == null ? null : in.readAllBytes();
        }
    }

    /** Every class the layer's mixin configs list (internal names). */
    private static Set<String> mixinClasses() throws IOException {
        return mixinConfigs().keySet();
    }

    /** The same, each with whether its config makes an injector optional that says nothing ({@code defaultRequire} 0, also Mixin's own default). */
    static java.util.Map<String, Boolean> mixinConfigs() throws IOException {
        java.util.Map<String, Boolean> out = new java.util.LinkedHashMap<>();
        try (Stream<Path> files = Files.list(Path.of("src/main/resources"))) {
            for (Path config : files.filter(p -> p.getFileName().toString().endsWith(".mixins.json")).toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(config)).getAsJsonObject();
                String pkg = json.get("package").getAsString().replace('.', '/');
                JsonObject injectors = json.getAsJsonObject("injectors");
                boolean optional = injectors == null || !injectors.has("defaultRequire") || injectors.get("defaultRequire").getAsInt() == 0;
                for (String key : List.of("mixins", "client", "server")) {
                    if (!json.has(key)) continue;
                    JsonArray list = json.getAsJsonArray(key);
                    for (var e : list) out.put(pkg + "/" + e.getAsString().replace('.', '/'), optional);
                }
            }
        }
        return out;
    }
}
