package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Every reader of an argmap (a captured head variable, an inject, an overwrite, a changed return value, a captured call) with every kind of token: three of
 * the five took {@code 2+3}, {@code this} or {@code 0:cast} for a number and failed the whole jar.
 */
class ArgmapTokens1201Test {
    private static final String STRING = "Ljava/lang/String;", OBJECT = "Ljava/lang/Object;", CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    /** The new parameters: an int, a String, a double, so that a wrong variable shows. */
    private static final String NEW = "(I" + STRING + "D)";

    /** What the old String is made of: {@code variables read (relative to the first new parameter, T = this)}, the helper's descriptor (- none), a cast. */
    private static final Map<String, String> TOKENS = new LinkedHashMap<>();
    static {
        TOKENS.put("1", "1 - false");
        TOKENS.put("Helper.make@", " ()" + STRING + " false");
        TOKENS.put("Helper.make@1", "1 (" + STRING + ")" + STRING + " false");
        TOKENS.put("Helper.make@0+2", "02 (ID)" + STRING + " false");
        TOKENS.put("Helper.make@this", "T (" + OBJECT + ")" + STRING + " false");
        TOKENS.put("Helper.make@0:cast", "0 (I)" + OBJECT + " true");
    }

    private interface Reader {
        /** The wrapper the reader makes, or null when the token does not fit. {@code first[0]}: the variable of the first new parameter. */
        MethodNode read(String token, boolean isStatic, int[] first);
    }

    private static ClassNode mixin() {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "mod/Mixin";
        c.superName = "java/lang/Object";
        return c;
    }

    private static MethodNode handler(ClassNode c, String desc, boolean isStatic, AnnotationNode a) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | (isStatic ? Opcodes.ACC_STATIC : 0), "hook", desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        c.methods.add(m);
        return m;
    }

    private static AnnotationNode annotation(String desc) {
        AnnotationNode a = new AnnotationNode(desc);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("old"))));
        return a;
    }

    private static MethodNode wrapped(ClassNode c, MethodNode h, AnnotationNode a, TargetRemap.Entry e) {
        return TargetRemap.wrap(c, h, a, e) ? c.methods.get(c.methods.size() - 1) : null;
    }

    private static Map<String, Reader> readers() {
        Map<String, Reader> out = new LinkedHashMap<>();
        out.put("head variable", (t, s, first) -> {
            ClassNode c = mixin();
            first[0] = s ? 0 : 1;
            return TargetRemap.headCaptureWrapper(c, handler(c, "(" + STRING + ")" + STRING, s, annotation("Lx/ModifyVariable;")), new TargetRemap.Entry(NEW + "V", List.of(t), ""), 0);
        });
        out.put("inject", (t, s, first) -> {
            ClassNode c = mixin();
            AnnotationNode a = annotation("Lorg/spongepowered/asm/mixin/injection/Inject;");
            first[0] = s ? 0 : 1;
            return wrapped(c, handler(c, "(" + STRING + CI + ")V", s, a), a, new TargetRemap.Entry(NEW + "V", List.of(t), ""));
        });
        out.put("overwrite", (t, s, first) -> {
            ClassNode c = mixin();
            AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Overwrite;");
            List<MethodNode> added = new ArrayList<>();
            first[0] = s ? 0 : 1;
            return TargetRemap.overwrite(c, handler(c, "(" + STRING + ")V", s, a), a, new TargetRemap.Entry(NEW + "V", List.of(t), ""), "now", added) ? added.get(0) : null;
        });
        out.put("return value", (t, s, first) -> {
            ClassNode c = mixin();
            AnnotationNode a = annotation("Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;");
            first[0] = s ? 1 : 2;
            return wrapped(c, handler(c, "(Ljava/util/List;" + STRING + ")Ljava/util/List;", s, a), a,
                    new TargetRemap.Entry(NEW + "Ljava/util/Set;", List.of(t), "Ljava/util/List;", List.of("retOld=Back.old", "retNew=Back.now")));
        });
        out.put("captured call", (t, s, first) -> {
            ClassNode c = mixin();
            AnnotationNode a = annotation("Lorg/spongepowered/asm/mixin/injection/Redirect;");
            first[0] = s ? 2 : 3;
            return wrapped(c, handler(c, "(J" + STRING + ")V", s, a), a, new TargetRemap.Entry(NEW + "V", List.of(t), "").capturing(1));
        });
        return out;
    }

    /** What the wrapper loads for the old String, in the form of {@link #TOKENS}; {@code at}: variable of the first new parameter. */
    private static String loads(MethodNode w, int at) {
        StringBuilder vars = new StringBuilder();
        String desc = "-";
        boolean cast = false;
        int thisLoads = 0;
        for (var in : w.instructions) {
            if (in instanceof VarInsnNode v && v.getOpcode() >= Opcodes.ILOAD && v.getOpcode() <= Opcodes.ALOAD) {
                if (v.var == 0 && v.getOpcode() == Opcodes.ALOAD && (w.access & Opcodes.ACC_STATIC) == 0) thisLoads++;
                else if (v.var == at || v.var == at + 1 || v.var == at + 2) vars.append(v.var - at);
            }
            if (in instanceof MethodInsnNode m && m.name.equals("make")) desc = m.desc;
            if (in instanceof TypeInsnNode t && t.getOpcode() == Opcodes.CHECKCAST && t.desc.equals("java/lang/String")) cast = true;
        }
        return (thisLoads > 1 ? "T" : "") + vars + " " + desc + " " + cast;
    }

    @Test
    void everyReaderTakesEveryToken() {
        for (var r : readers().entrySet()) for (var t : TOKENS.entrySet()) {
            int[] first = new int[1];
            MethodNode w = r.getValue().read(t.getKey(), false, first);
            assertNotNull(w, r.getKey() + " " + t.getKey());
            assertEquals(t.getValue(), loads(w, first[0]), r.getKey() + " " + t.getKey());
        }
    }

    @Test
    void theTargetItselfAsTheOldParameter() {
        for (var r : readers().entrySet()) {
            int[] first = new int[1];
            MethodNode w = r.getValue().read("this", false, first);
            // a variable at the head: there is none the answer could go to
            if (r.getKey().equals("head variable")) assertEquals(null, w);
            else assertEquals("T - true", loads(w, first[0]), r.getKey());
        }
    }

    @Test
    void aStaticHookHasNoTarget() {
        for (var r : readers().entrySet()) for (String t : List.of("this", "Helper.make@this")) assertEquals(null, r.getValue().read(t, true, new int[1]), r.getKey() + " " + t);
        for (var r : readers().entrySet()) {
            int[] first = new int[1];
            assertEquals("02 (ID)" + STRING + " false", loads(r.getValue().read("Helper.make@0+2", true, first), first[0]), r.getKey());
        }
    }

    @Test
    void whatDoesNotFitIsRefusedNotThrown() {
        for (var r : readers().entrySet()) for (String t : List.of("0", "7", "x", "", "Helper.make@7", "Helper.make@0+", "Helper.make@0+x", "Helper.make@:cast", "make@0", "-1"))
            assertEquals(null, r.getValue().read(t, false, new int[1]), r.getKey() + " '" + t + "'");
    }

    /** A repair that fails on one hook loses that hook, says so and keeps the others. */
    @Test
    void aFailingHookGoesAlone() {
        ClassNode c = mixin();
        AnnotationNode bad = annotation("Lorg/spongepowered/asm/mixin/injection/Inject;"), good = annotation("Lorg/spongepowered/asm/mixin/injection/Inject;");
        bad.values.set(1, new ArrayList<Object>(List.of("broken()V")));
        good.values.set(1, new ArrayList<Object>(List.of("fine()V")));
        handler(c, "(" + CI + ")V", false, bad);
        MethodNode kept = new MethodNode(Opcodes.ACC_PRIVATE, "other", "(" + CI + ")V", null, null);
        kept.instructions.add(new InsnNode(Opcodes.RETURN));
        kept.visibleAnnotations = new ArrayList<>(List.of(good));
        c.methods.add(kept);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return true; }
            public Lookup methods(String owner, String name) {
                if (name.equals("broken")) throw new NumberFormatException("2+3");
                return new Lookup(List.of("()V"), List.of("()V"), true);
            }
            public Boolean isStatic(String owner, String name, String d) { return false; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        assertTrue(InjectionRepair.run(c, List.of("net/minecraft/Target"), idx, Map.of(), counts));
        assertEquals(List.of(kept), c.methods);
        assertFalse(InjectionRepair.injectorAnnotations(kept).isEmpty());
        assertEquals(1, counts.dropped);
        assertEquals(1, counts.droppedTargets.size());
        assertTrue(counts.droppedTargets.get(0).startsWith("method\tbroken()V\tthe repair of the handler hook failed"), counts.droppedTargets.toString());
        assertTrue(counts.notes.stream().anyMatch(n -> n.contains("broken()V dropped")), counts.notes.toString());
        assertEquals(1, counts.exact);
        assertEquals(Type.VOID_TYPE, Type.getReturnType(kept.desc));
    }
}
