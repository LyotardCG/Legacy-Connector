package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

/**
 * A made-up neighbour of 1.4.7 over its real names: {@code ze} is Entity (1.4.7 {@code lq}), {@code zi} the dropped item ({@code px}, whose {@code a} is the age, an int, and
 * {@code c} the hover start).
 */
class NeighbourNamesTest {
    private static NeighbourNames table() throws IOException {
        return NeighbourNames.parse("test", "1.4.7", new BufferedReader(new StringReader(String.join("\n",
                "C\tze\tlq", "C\tzi\tpx", "C\tzg\tnet/minecraft/src/Gone", "C\tpx\tpx",
                "F\tze\tu\tt", "F\tzi\td\tc", "F\tzi\ta\tfield_70294_a", "F\tpx\td\tc", "F\tpx\ta\tfield_70294_a",
                "M\tze\tq\t()V\tj_", "M\tze\tr\t()V\tfunc_1_gone"))));
    }

    /** The references plus fifteen that resolve in both, so that there are enough to judge by. */
    private static boolean better(String... refs) throws IOException {
        List<String> all = new ArrayList<>(List.of(refs));
        for (int i = 0; i < 15; i++) all.add("px d F");
        return few(all.toArray(String[]::new));
    }

    private static boolean few(String... refs) throws IOException {
        Set<String[]> set = new HashSet<>();
        for (String r : refs) set.add(r.split(" "));
        return table().better(set, Map.of("mod/Mine", new String[] {"ze"}));
    }

    @Test
    void takenWhenItResolvesMoreAndLosesNothing() throws IOException {
        assertTrue(better("ze u D", "ze q ()V", "zi d F"));
        assertTrue(better("mod/Mine q ()V"), "a method inherited by a class of the mod counts");
    }

    @Test
    void refusedWhenItLosesOne() throws IOException {
        assertFalse(better("ze u D", "ze q ()V", "zi d F", "lq j_ ()V"));
    }

    @Test
    void refusedWhenBothResolveTheSame() throws IOException {
        assertFalse(better("px d F"));
    }

    @Test
    void refusedWhenOnlyAFewMatchByChance() throws IOException {
        List<String> refs = new ArrayList<>(List.of("ze q ()V"));
        for (int i = 0; i < 14; i++) refs.add("lq zz" + i + " ()V"); // a game class, no such member
        for (int i = 0; i < 8; i++) refs.add("px d F");
        assertFalse(few(refs.toArray(String[]::new)), "9 of 9 known ones are resolved, but 14 are not known: no majority");
    }

    /** A 1.2.5 mod of a few recipes: every one of its references happens to exist in the neighbour. */
    @Test
    void refusedWithTooFewReferences() throws IOException {
        assertFalse(few("ze u D", "ze q ()V", "zi d F"));
    }

    @Test
    void aFieldOfAnotherKindOfTypeIsNoLossAndNoGain() throws IOException {
        assertTrue(better("ze u D", "ze q ()V", "px a Lur;"), "1.4.7's px.a is an int: the reference never linked there");
        assertFalse(better("ze u D", "ze q ()V", "px a I"), "a reference that links in 1.4.7 is a loss");
        assertFalse(better("px d Lur;"), "both resolve it: nothing gained");
    }

    /** 1.4.7: {@code lq.p} is Entity.worldObj (World), {@code lq.n} Entity.riddenByEntity (Entity); {@code zi} is the dropped item in the neighbour. */
    @Test
    void aFieldOfAnUnrelatedClassIsNoLoss() throws IOException {
        assertTrue(better("ze u D", "ze q ()V", "lq p Lzi;"), "a dropped item is no World");
    }

    @Test
    void aFieldWhoseTypeMayStillFitIsALoss() throws IOException {
        assertFalse(better("ze u D", "ze q ()V", "lq n Lzi;"), "a dropped item is an Entity");
        assertFalse(better("ze u D", "ze q ()V", "lq n Lmod/api/Thing;"), "a type we do not know");
        assertFalse(better("ze u D", "ze q ()V", "lq n Lmod/Mine;"), "the mod's own class");
        assertFalse(better("ze u D", "ze q ()V", "px a F"), "a float for an int: both primitive");
    }

    @Test
    void namesTheFieldsAndBothTypes() throws IOException {
        Set<String[]> refs = new HashSet<>(List.of(new String[] {"ze", "u", "D"}, new String[] {"px", "a", "Lzi;"}));
        assertEquals(List.of("px.a: the jar wants Lnet/minecraft/src/EntityItem;, 1.4.7 has I age"), table().score(refs, Map.of()).otherKind());
    }

    @Test
    void renamesReferencesOverridesAndInheritedMembers() throws IOException {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "mod/Mine", null, "ze", null);
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC, "q", "()V", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, "ze", "q", "()V", false);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, "mod/Mine", "u", "D"); // through the mod's class
        m.visitInsn(Opcodes.POP2);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "zi", "q", "()V", false); // declared by Entity
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "ze", "r", "()V", false); // gone in 1.4.7
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "zg", "a", "()V", false); // its class is gone
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "k", "(Lzi;)Lze;", null, null).visitEnd(); // the mod's own
        cw.visitEnd();
        Map<String, byte[]> jar = new HashMap<>(Map.of("mod/Mine", cw.toByteArray()));
        table().rename(jar, "1.4.7");

        ClassNode node = new ClassNode();
        new ClassReader(jar.get("mod/Mine")).accept(node, 0);
        assertEquals("lq", node.superName);
        assertEquals(List.of("j_()V", "k(Lpx;)Llq;"), node.methods.stream().map(x -> x.name + x.desc).toList());
        List<String> refs = new ArrayList<>();
        for (var i : node.methods.get(0).instructions) {
            if (i instanceof MethodInsnNode c) refs.add(c.owner + "." + c.name);
            if (i instanceof FieldInsnNode f) refs.add(f.owner + "." + f.name);
        }
        assertEquals(List.of("lq.j_", "mod/Mine.t", "px.j_", "lq.func_1_gone", "net/minecraft/src/Gone.a"), refs);
    }

    /** A mod class in the default package that has the letters of a game class is the mod's. */
    @Test
    void theJarsOwnClassKeepsItsName() throws IOException {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "zi", null, "java/lang/Object", null);
        cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "q", "()V", null, null).visitEnd();
        cw.visitEnd();
        Map<String, byte[]> jar = new HashMap<>(Map.of("zi", cw.toByteArray()));
        table().rename(jar, "1.4.7");
        ClassNode node = new ClassNode();
        new ClassReader(jar.get("zi")).accept(node, 0);
        assertEquals("zi", node.name);
        assertEquals("q", node.methods.get(0).name);
    }
}
