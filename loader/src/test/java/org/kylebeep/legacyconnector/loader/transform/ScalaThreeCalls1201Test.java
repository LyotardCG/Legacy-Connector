package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A Scala 2.13 mod's calls of a library that Scala 3 compiled: trait set-up, specialised copies and intersection results. The rewritten code runs. */
class ScalaThreeCalls1201Test implements Opcodes {
    private static final String TRAIT = "cats/test/Sum", IMPL = "test/mod/IntSum", OBJ = "Ljava/lang/Object;";

    private static CallAdapter1201.Lookup library(Map<String, List<String>> methods) {
        return new CallAdapter1201.Lookup() {
            @Override
            public Collection<String> candidates(String owner, String name) {
                return methods.getOrDefault(owner + "." + name, List.of());
            }

            @Override
            public boolean assignable(String from, String to) {
                return from.equals(to);
            }
        };
    }

    private static MethodInsnNode call(MethodNode m, int op, String owner, String name, String desc, boolean itf) {
        MethodInsnNode call = new MethodInsnNode(op, owner, name, desc, itf);
        m.instructions.add(call);
        return call;
    }

    /** A method of the mod that hands its arguments to the trait's static forwarder {@code name}, as scalac 2.13 writes it. */
    private static MethodInsnNode forwarder(ClassNode c, String own, String desc, String name) {
        MethodNode m = new MethodNode(ACC_PUBLIC, own, desc, null, null);
        m.visitVarInsn(ALOAD, 0);
        int slot = 1;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.visitVarInsn(t.getOpcode(ILOAD), slot);
            slot += t.getSize();
        }
        MethodInsnNode call = call(m, INVOKESTATIC, TRAIT, name, "(L" + TRAIT + ";" + desc.substring(1), true);
        m.visitInsn(Type.getReturnType(desc).getOpcode(IRETURN));
        m.maxStack = m.maxLocals = slot + 1;
        c.methods.add(m);
        return call;
    }

    @Test
    void traitSetUpAndSpecialisedCopiesRun() throws Exception {
        ClassNode trait = new ClassNode();
        trait.visit(V17, ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT, TRAIT, null, "java/lang/Object", null);
        trait.visitMethod(ACC_PUBLIC | ACC_ABSTRACT, "combine", "(" + OBJ + OBJ + ")" + OBJ, null, null);
        trait.visitMethod(ACC_PUBLIC | ACC_ABSTRACT, "same", "(" + OBJ + "I)Z", null, null);

        ClassNode mod = new ClassNode();
        mod.visit(V17, ACC_PUBLIC, IMPL, null, "java/lang/Object", new String[] {TRAIT});
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitVarInsn(ALOAD, 0);
        init.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitVarInsn(ALOAD, 0);
        MethodInsnNode setUp = call(init, INVOKESTATIC, TRAIT, "$init$", "(L" + TRAIT + ";)V", true);
        init.visitInsn(RETURN);
        init.maxStack = init.maxLocals = 1;
        mod.methods.add(init);
        // combine(a, b) = a.longValue() - b.longValue(), so that swapped arguments show
        MethodNode combine = new MethodNode(ACC_PUBLIC, "combine", "(" + OBJ + OBJ + ")" + OBJ, null, null);
        for (int i = 1; i <= 2; i++) {
            combine.visitVarInsn(ALOAD, i);
            combine.visitTypeInsn(CHECKCAST, "java/lang/Long");
            combine.visitMethodInsn(INVOKEVIRTUAL, "java/lang/Long", "longValue", "()J", false);
        }
        combine.visitInsn(LSUB);
        combine.visitMethodInsn(INVOKESTATIC, "java/lang/Long", "valueOf", "(J)Ljava/lang/Long;", false);
        combine.visitInsn(ARETURN);
        combine.maxStack = combine.maxLocals = 4;
        mod.methods.add(combine);
        MethodNode same = new MethodNode(ACC_PUBLIC, "same", "(" + OBJ + "I)Z", null, null);
        same.visitVarInsn(ALOAD, 1);
        same.visitTypeInsn(CHECKCAST, "java/lang/Double");
        same.visitMethodInsn(INVOKEVIRTUAL, "java/lang/Double", "intValue", "()I", false);
        same.visitVarInsn(ILOAD, 2);
        same.visitInsn(ISUB);
        same.visitInsn(IRETURN);
        same.maxStack = same.maxLocals = 3;
        mod.methods.add(same);
        MethodInsnNode longs = forwarder(mod, "combine$mcJ$sp", "(JJ)J", "combine$mcJ$sp$");
        MethodInsnNode doubles = forwarder(mod, "same$mcD$sp", "(DI)Z", "same$mcD$sp$");

        var library = library(Map.of(TRAIT + ".combine", List.of("(" + OBJ + OBJ + ")" + OBJ), TRAIT + ".same", List.of("(" + OBJ + "I)Z")));
        assertNotNull(ScalaThreeCalls1201.apply(init, setUp, library));
        assertNotNull(ScalaThreeCalls1201.apply(mod.methods.get(3), longs, library));
        assertNotNull(ScalaThreeCalls1201.apply(mod.methods.get(4), doubles, library));

        class Loader extends ClassLoader {
            Class<?> define(ClassNode n) {
                ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                n.accept(w);
                byte[] b = w.toByteArray();
                return defineClass(n.name.replace('/', '.'), b, 0, b.length);
            }
        }
        Loader loader = new Loader();
        loader.define(trait);
        Class<?> type = loader.define(mod);
        Object sum = type.getConstructor().newInstance();
        assertEquals(5L, type.getMethod("combine$mcJ$sp", long.class, long.class).invoke(sum, 7L, 2L));
        assertEquals(true, type.getMethod("same$mcD$sp", double.class, int.class).invoke(sum, 4.5, 3));
    }

    @Test
    void aTraitWithFieldsKeepsItsSetUp() {
        MethodNode m = new MethodNode(ACC_PUBLIC, "<init>", "()V", null, null);
        MethodInsnNode call = call(m, INVOKESTATIC, TRAIT, "$init$", "(L" + TRAIT + ";)V", true);
        assertNotNull(ScalaThreeCalls1201.apply(m, call, library(Map.of(TRAIT + ".$init$", List.of("()V")))));
        assertEquals(INVOKEINTERFACE + " $init$ ()V", call.getOpcode() + " " + call.name + " " + call.desc);
    }

    @Test
    void anIntersectionResultIsCastBack() {
        MethodNode m = new MethodNode(ACC_PUBLIC, "list", "()Lcats/Traverse;", null, null);
        MethodInsnNode call = call(m, INVOKEVIRTUAL, "cats/implicits$", "list", "()Lcats/Traverse;", false);
        assertNotNull(ScalaThreeCalls1201.apply(m, call, library(Map.of("cats/implicits$.list", List.of("()Lcats/Align;")))));
        assertEquals("()Lcats/Align;", call.desc);
        assertEquals("cats/Traverse", ((org.objectweb.asm.tree.TypeInsnNode) call.getNext()).desc);
    }

    @Test
    void whatTheLibraryDoesNotDeclareStaysAsItIs() {
        MethodNode m = new MethodNode(ACC_PUBLIC, "x", "()V", null, null);
        var empty = library(Map.of());
        assertNull(ScalaThreeCalls1201.apply(m, call(m, INVOKESTATIC, TRAIT, "gone$mcI$sp$", "(L" + TRAIT + ";I)I", true), empty));
        assertNull(ScalaThreeCalls1201.apply(m, call(m, INVOKEVIRTUAL, "cats/implicits$", "gone", "()Lcats/Traverse;", false), empty));
        // another library, or a mod's own trait
        assertNull(ScalaThreeCalls1201.apply(m, call(m, INVOKESTATIC, "other/Trait", "$init$", "(Lother/Trait;)V", true), empty));
    }
}
