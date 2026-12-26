package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** EnumHelper takes what Constructor.newInstance takes: DivineRPG passes the int 0 for a tool material's float efficiency. */
class LegacyEnumsWideningTest {
    enum Tool {
        WOOD(0, 0F, 0D, 0L);

        final int level;
        final float speed;
        final double damage;
        final long uses;

        Tool(int level, float speed, double damage, long uses) {
            this.level = level;
            this.speed = speed;
            this.damage = damage;
            this.uses = uses;
        }
    }

    enum Overloaded {
        A(0D);

        final String by;

        Overloaded(double d) { by = "double " + d; }

        Overloaded(long l) { by = "long " + l; }

        Overloaded(int i) { by = "int " + i; }
    }

    /** A shim tier: a class that stands in for an enum. */
    public static class Pseudo {
        static final List<Pseudo> ALL = new ArrayList<>();
        final String name;
        final String by;

        public Pseudo(String name, double d) { this(name, "double " + d); }

        public Pseudo(String name, float f) { this(name, "float " + f); }

        private Pseudo(String name, String by) {
            this.name = name;
            this.by = by;
            ALL.add(this);
        }

        public static Pseudo[] values() { return ALL.toArray(new Pseudo[0]); }

        public String name() { return name; }

        @Override
        public String toString() { return name; }
    }

    @Test
    void intsAndCharsAreWidenedAndArriveConverted() {
        Tool t = LegacyEnums.add(Tool.class, "ICE", 'A', 0, 9.5F, (short) 7);
        assertNotNull(t);
        assertEquals(65, t.level);
        assertEquals(0F, t.speed);
        assertEquals(9.5D, t.damage);
        assertEquals(7L, t.uses);
        assertTrue(List.of(Tool.values()).contains(t));
    }

    @Test
    void namedParameterTypesWidenToo() throws Exception {
        Class<?>[] types = {int.class, float.class, double.class, long.class};
        assertEquals(3F, LegacyEnums.add(Tool.class, "TYPED", types, new Object[] {1, 3, 4, 5}).speed);
        assertEquals(3F, LegacyEnums.make(Tool.class, "MADE", 9, types, new Object[] {1, 3, 4, 5}).speed);
    }

    @Test
    void narrowingAndNullStayRefused() {
        assertNull(LegacyEnums.add(Tool.class, "BAD", 1.0F, 0F, 0D, 0L));
        assertNull(LegacyEnums.add(Tool.class, "BAD", 1, null, 0D, 0L));
        assertNull(LegacyEnums.add(Tool.class, "BAD", true, 0F, 0D, 0L));
    }

    @Test
    void theExactConstructorWinsThenTheNearest() {
        assertEquals("int 4", LegacyEnums.add(Overloaded.class, "I", 4).by);
        assertEquals("int 4", LegacyEnums.add(Overloaded.class, "S", (short) 4).by);
        assertEquals("long 4", LegacyEnums.add(Overloaded.class, "L", 4L).by);
        assertEquals("double 4.0", LegacyEnums.add(Overloaded.class, "F", 4F).by);
    }

    @Test
    void classesStandingInForEnumsWidenTheSameWay() {
        assertEquals("float 4.0", ((Pseudo) LegacyEnums.addClassConstant(Pseudo.class, "P", new Object[] {4})).by);
        assertEquals("double 4.0", ((Pseudo) LegacyEnums.addClassConstant(Pseudo.class, "Q", new Object[] {4D})).by);
    }

    /** The table agrees with reflection itself for every pair of box and primitive. */
    @Test
    void theRuleIsReflectionsOwn() throws Exception {
        Object[] values = {(byte) 1, (short) 1, 'a', 1, 1L, 1F, 1D, true};
        for (var m : Takes.class.getDeclaredMethods()) {
            if (!m.getName().equals("take")) continue;
            for (Object v : values) {
                boolean accepted;
                try {
                    m.invoke(null, v);
                    accepted = true;
                } catch (IllegalArgumentException e) {
                    accepted = false;
                }
                assertEquals(accepted, ReflectiveArguments.distance(m.getParameterTypes(), new Object[] {v}) >= 0, v.getClass() + " for " + m);
            }
        }
    }

    static final class Takes {
        static void take(byte v) {}

        static void take(short v) {}

        static void take(char v) {}

        static void take(int v) {}

        static void take(long v) {}

        static void take(float v) {}

        static void take(double v) {}

        static void take(boolean v) {}
    }
}
