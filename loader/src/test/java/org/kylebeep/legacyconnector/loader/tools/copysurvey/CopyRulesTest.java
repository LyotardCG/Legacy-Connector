package org.kylebeep.legacyconnector.loader.tools.copysurvey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.shim.ShimLiveness;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;

/**
 * The copy survey's rules on a small old game: {@code Old_X} is class X of the old Minecraft, {@code Shim_X} the hand-written class that stands in for it. An
 * old class without a shim class is one the layer generates empty.
 */
class CopyRulesTest {
    private static final LegacyVersion V = LegacyVersion.V1_12_2;
    private static final Map<String, String> PLACES = Map.of("Block", "net/minecraft/block/Block", "Screen", "net/minecraft/client/gui/Screen");

    // ---------------------------------------------------------------- the old game

    static class Old_Stack {
        int tag;

        int size() {
            return tag + 1;
        }

        int hollow() {
            return tag * 2;
        }

        int split(int n) {
            return tag / n;
        }

        int twice() {
            return size() * 2;
        }

        int kind() {
            return 7;
        }

        int limit() {
            return 64;
        }
    }

    static class Old_SubStack extends Old_Stack {
        @Override
        int kind() {
            return 8;
        }
    }

    static class Old_Block {
        int id() {
            return 1;
        }
    }

    static class Old_BlockThing extends Old_Block {
        int own = 3;
    }

    static class Old_View {
        private int id = 4;

        int id2() {
            return id * 2;
        }

        void setId() {
            id = 5;
        }
    }

    static class Old_Screen {
        static int width() {
            return 320;
        }
    }

    static class Old_Point {
        final int x;

        Old_Point(int x) {
            this.x = x;
        }

        int doubled() {
            return x * 2;
        }
    }

    static class Old_Helper {
        static final List<String> NAMES = new ArrayList<>();
        static int counter;
        static final int[] TABLE = {3, 1, 2};
        static final int[] SCRATCH = {0, 0};
        static final String[] FILLED = new String[4];

        static {
            for (int i = 0; i < FILLED.length; i++) FILLED[i] = "n" + helperName(i);
            NAMES.add("a");
        }

        static int pure(int a) {
            return a * 31 + 7;
        }

        static int chain(int a) {
            return inner(a) + pure(a);
        }

        private static int inner(int a) {
            return a - 1;
        }

        static int helperName(int i) {
            return i + 1;
        }

        static void nothing() {}

        static Object none() {
            return null;
        }

        static List<String> noList() {
            return null;
        }

        static int count() {
            return counter;
        }

        static void names(String s) {
            NAMES.add(s);
        }

        static int table(int i) {
            return TABLE[i];
        }

        static String filled(int i) {
            return FILLED[i];
        }

        static int scratch(int i) {
            SCRATCH[0] = i;
            return SCRATCH[0] + 1;
        }

        static synchronized int locked(int a) {
            return a + 1;
        }

        static int block(Object o) {
            synchronized (o) {
                return o.hashCode();
            }
        }

        static void registers() {
            registerThing("x");
        }

        static void registerThing(String name) {
            NAMES.add(name);
        }

        static int stackSize(Old_Stack s) {
            return s.size();
        }

        static int stackHollow(Old_Stack s) {
            return s.hollow();
        }

        static int stackSplit(Old_Stack s) {
            return s.split(2);
        }

        static int stackTwice(Old_Stack s) {
            return s.twice();
        }

        static int stackKind(Old_Stack s) {
            return s.kind();
        }

        static int screen() {
            return Old_Screen.width();
        }

        static int point(int x) {
            return new Old_Point(x).doubled();
        }

        static boolean test(Object o) {
            return o instanceof Old_Point;
        }
    }

    // ---------------------------------------------------------------- the shim

    static class Shim_Stack {
        int size() {
            return hashCode();
        }

        int hollow() {
            return 0;
        }
    }

    static class Shim_SubStack extends Shim_Stack {}

    /** Holds a modern object beside the old-looking field. */
    static class Shim_View {
        private int id = 4;
        Object modern = this;
    }

    static class Shim_Block {
        int id() {
            return hashCode();
        }
    }

    // ---------------------------------------------------------------- the tests

    @Test
    void codeOnItsOwnIsCopied() throws IOException {
        assertCopy(1, "Helper", "pure(I)I");
        assertCopy(3, "Helper", "chain(I)I"); // itself, inner, pure
        assertCopy(1, "Helper", "stackSize(LStack;)I");
        assertCopy(2, "Helper", "stackTwice(LStack;)I"); // twice() is missing in the shim and comes along
        assertCopy(1, "Stack", "limit()I"); // a constant that is not the stub's default
    }

    @Test
    void constantsAreCopiedButStateIsNot() throws IOException {
        assertCopy(1, "Helper", "table(I)I");
        assertCopy(2, "Helper", "filled(I)Ljava/lang/String;"); // the loop that fills the array calls helperName
        assertCopy(0, "Helper", "TABLE:[I");
        assertRefused(CopyRules.Reason.STATIC_STATE, "Helper", "count()I");
        assertRefused(CopyRules.Reason.STATIC_STATE, "Helper", "names(Ljava/lang/String;)V");
        assertRefused(CopyRules.Reason.STATIC_STATE, "Helper", "scratch(I)I");
        assertRefused(CopyRules.Reason.STATIC_STATE, "Helper", "NAMES:Ljava/util/List;");
    }

    @Test
    void aStubThatAlreadyDoesTheSameIsLeftAlone() throws IOException {
        assertEquals(CopyRules.Outcome.STUB_RIGHT, judge("Helper", "nothing()V").outcome());
        assertEquals(CopyRules.Outcome.STUB_RIGHT, judge("Helper", "none()Ljava/lang/Object;").outcome());
        assertEquals(CopyRules.Outcome.COPYABLE, judge("Helper", "noList()Ljava/util/List;").outcome(), "the stub gives an empty list, the old code null");
    }

    @Test
    void whatTheShimLacksIsRefused() throws IOException {
        assertRefused(CopyRules.Reason.INSTANCE_STATE, "Stack", "split(I)I");
        assertRefused(CopyRules.Reason.INSTANCE_STATE, "Stack", "tag:I");
        assertRefused(CopyRules.Reason.INSTANCE_STATE, "Helper", "stackSplit(LStack;)I");
        assertRefused(CopyRules.Reason.STUB, "Helper", "stackHollow(LStack;)I"); // the shim method is itself empty
        assertRefused(CopyRules.Reason.STUB, "Helper", "test(Ljava/lang/Object;)Z");
        assertRefused(CopyRules.Reason.CONSTRUCTOR, "Stack", "<init>()V");
    }

    @Test
    void anOverrideInTheOldGameRefusesTheBaseMethod() throws IOException {
        assertRefused(CopyRules.Reason.OVERRIDDEN, "Stack", "kind()I");
        assertRefused(CopyRules.Reason.OVERRIDDEN, "Helper", "stackKind(LStack;)I");
    }

    @Test
    void otherReasons() throws IOException {
        assertRefused(CopyRules.Reason.LOCKS, "Helper", "locked(I)I");
        assertRefused(CopyRules.Reason.LOCKS, "Helper", "block(Ljava/lang/Object;)I");
        assertRefused(CopyRules.Reason.REGISTERS, "Helper", "registers()V");
        assertRefused(CopyRules.Reason.CLIENT, "Helper", "screen()I");
        assertRefused(CopyRules.Reason.CLIENT, "Screen", "width()I");
        assertRefused(CopyRules.Reason.GAME_OBJECT, "BlockThing", "<init>()V");
        assertEquals(CopyRules.Reason.CALLBACK, rules(40).judge(key("Stack", "twice()I"), true, false).reason());
        assertEquals(CopyRules.Outcome.ANSWERED, rules(40).judge(key("Helper", "count()I"), false, true).outcome());
        assertEquals(CopyRules.Outcome.NOT_FOUND, judge("Helper", "absent()V").outcome());
    }

    @Test
    void aPlainClassIsCopiedWholeWhenSomethingMakesOne() throws IOException {
        assertCopy(3, "Helper", "point(I)I"); // point, the constructor, doubled
        assertRefused(CopyRules.Reason.NO_INSTANCE, "Point", "doubled()I");
        CopyRules rules = rules(40);
        rules.used(List.of(key("Point", "<init>(I)V")));
        assertEquals(CopyRules.Outcome.COPYABLE, rules.judge(key("Point", "doubled()I"), false, false).outcome());
        assertEquals(CopyRules.Outcome.COPYABLE, rules.judge(key("Point", "x:I"), false, false).outcome());
    }

    @Test
    void aPrivateFieldOfAViewIsNotTrusted() throws IOException {
        CopyRules rules = rules(40);
        CopyRules.Verdict v = rules.judge(key("View", "id2()I"), false, false);
        assertEquals(CopyRules.Reason.INSTANCE_STATE, v.reason(), v.detail());
        assertTrue(v.detail().contains("keeps its state elsewhere"), v.detail());
        assertEquals(CopyRules.Reason.INSTANCE_STATE, rules.judge(key("View", "setId()V"), false, false).reason(), "the modern object would not hear of it");
    }

    @Test
    void aRelaxedRuleShowsTheNextObstacle() throws IOException {
        CopyRules rules = rules(40);
        rules.relax(Set.of(CopyRules.Reason.INSTANCE_STATE));
        assertEquals(CopyRules.Outcome.COPYABLE, rules.judge(key("Stack", "split(I)I"), false, false).outcome());
        assertEquals(CopyRules.Reason.STUB, rules.judge(key("Helper", "stackHollow(LStack;)I"), false, false).reason());
        rules.relax(Set.of());
        assertEquals(CopyRules.Reason.INSTANCE_STATE, rules.judge(key("Stack", "split(I)I"), false, false).reason());
    }

    @Test
    void theSizeLimitCounts() throws IOException {
        CopyRules.Verdict v = rules(2).judge(key("Helper", "chain(I)I"), false, false);
        assertEquals(CopyRules.Reason.TOO_LARGE, v.reason());
        assertEquals(3, v.methods());
    }

    @Test
    void reportNamesAreRead() {
        assertEquals("a/b/C.<init>(La/D;)V", CopySurvey.slashes("a.b.C.<init>(La.D;)V"));
        assertEquals("a/b/C$E.f:La/D;", CopySurvey.slashes("a.b.C$E.f:La.D;"));
        assertEquals("a/C.<init>(I)V -> (La/D;)V", CopySurvey.slashes("a.C.<init>(I)V -> (La.D;)V"));
    }

    // ---------------------------------------------------------------- set-up

    private static void assertCopy(int methods, String cls, String member) throws IOException {
        CopyRules.Verdict v = judge(cls, member);
        assertEquals(CopyRules.Outcome.COPYABLE, v.outcome(), member + ": " + v);
        assertNull(v.reason());
        assertEquals(methods, v.methods(), member + ": " + v.closure());
    }

    private static void assertRefused(CopyRules.Reason reason, String cls, String member) throws IOException {
        CopyRules.Verdict v = judge(cls, member);
        assertEquals(CopyRules.Outcome.REFUSED, v.outcome(), member + ": " + v);
        assertEquals(reason, v.reason(), member + ": " + v.detail());
    }

    private static CopyRules.Verdict judge(String cls, String member) throws IOException {
        return rules(40).judge(key(cls, member), false, false);
    }

    private static final Set<String> SHIM = Set.of("Stack", "SubStack", "Block", "View");

    private static String place(String simple) {
        return (SHIM.contains(simple) ? V.shimPrefix() : V.synthPrefix()) + PLACES.getOrDefault(simple, "net/minecraft/test/" + simple);
    }

    private static String key(String cls, String member) {
        for (String s : List.of("Stack", "Point")) member = member.replace("L" + s + ";", "L" + place(s) + ";");
        return place(cls) + "." + member;
    }

    private static ClassNode read(Class<?> type) throws IOException {
        ClassNode node = new ClassNode();
        Remapper names = new Remapper() {
            @Override
            public String map(String name) {
                int at = Math.max(name.indexOf("$Old_"), name.indexOf("$Shim_"));
                return at < 0 ? name : place(name.substring(name.indexOf('_', at) + 1));
            }
        };
        try (InputStream in = type.getResourceAsStream("/" + type.getName().replace('.', '/') + ".class")) {
            new ClassReader(in).accept(new ClassRemapper(node, names), ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return node;
    }

    private static CopyRules rules(int limit) throws IOException {
        List<ClassNode> old = new ArrayList<>();
        Map<String, ClassInfo> shim = new HashMap<>();
        for (Class<?> c : CopyRulesTest.class.getDeclaredClasses()) {
            if (c.getSimpleName().startsWith("Old_")) old.add(read(c));
            else if (c.getSimpleName().startsWith("Shim_")) {
                ClassNode n = read(c);
                shim.put(n.name, ClassInfo.of(n));
            }
        }
        assertEquals(4, shim.size());
        assertTrue(old.size() > 6);
        ShimLiveness liveness = new ShimLiveness();
        liveness.stubs.put(place("Stack") + ".hollow()I", "C:0");
        return new CopyRules(new OldGame(old), V, new ShimIndex(shim), CopyRulesTest.class.getClassLoader(), liveness, limit);
    }
}
