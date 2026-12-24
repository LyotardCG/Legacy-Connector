package org.kylepitcock.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A compat pass that does not match the class it finds is skipped (class restored, noted) instead of failing the jar's translation (issue 662). */
class CompatPassGuard1201Test {
    private static ClassNode cls(String name, String superName) {
        ClassNode n = new ClassNode(Opcodes.ASM9);
        n.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, superName, new String[] {"java/lang/Runnable"});
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "run", "()V", null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 0;
        m.maxLocals = 1;
        n.methods.add(m);
        n.fields.add(new FieldNode(Opcodes.ACC_PRIVATE, "value", "I", null, null));
        return n;
    }

    private static byte[] bytes(ClassNode n) {
        ClassWriter w = new ClassWriter(0);
        n.accept(w);
        return w.toByteArray();
    }

    @Test
    void aPassThatDoesNotMatchIsSkippedAndTheClassIsKeptAsItWas() {
        // the pass counts the class's handleAnimations calls before it changes anything: a class without the one it expects throws
        ClassNode screen = cls(PalladiumGeckoRenderLayer1201.TARGET_CLASS, "java/lang/Object");
        byte[] before = bytes(screen);
        List<String> notes = new ArrayList<>();
        CompatPassGuard1201 guard = new CompatPassGuard1201(List.of(screen), notes);

        assertEquals(0, guard.run(screen, PalladiumGeckoRenderLayer1201::apply));
        assertEquals(1, guard.skipped());
        assertTrue(java.util.Arrays.equals(before, bytes(screen)), "the class is as it was before the pass");
        assertEquals(1, notes.size());
        assertTrue(notes.get(0).startsWith("Compat pass PalladiumGeckoRenderLayer1201.apply skipped on net.threetag.palladium.compat.geckolib.renderlayer.GeckoRenderLayer: "), notes.get(0));
    }

    @Test
    void whatAPassChangedBeforeItThrewIsUndone() {
        ClassNode node = cls("net/habb/alienevo/client/Thing", "java/lang/Object");
        byte[] before = bytes(node);
        List<String> notes = new ArrayList<>();
        CompatPassGuard1201 guard = new CompatPassGuard1201(List.of(node), notes);

        int answer = guard.run(node, n -> {
            n.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "added", "()V", null, null));
            n.fields.clear();
            n.interfaces.clear();
            n.superName = "java/lang/Thread";
            throw new IllegalStateException("unexpected shape");
        });
        assertEquals(0, answer);
        assertTrue(java.util.Arrays.equals(before, bytes(node)), "methods, fields, interfaces and super class are restored");
        assertTrue(notes.get(0).contains("unexpected shape"), notes.get(0));

        // the next pass runs on the restored class
        assertEquals(1, guard.run(node, n -> n.methods.size()));
    }

    @Test
    void aMatchingPassKeepsItsChanges() {
        ClassNode node = cls("net/habb/alienevo/client/Thing", "java/lang/Object");
        CompatPassGuard1201 guard = new CompatPassGuard1201(List.of(node), new ArrayList<>());
        assertEquals(1, guard.run(node, n -> {
            n.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "added", "()V", null, null));
            return 1;
        }));
        assertEquals(2, node.methods.size());
        assertEquals(0, guard.skipped());
    }

    @Test
    void aClassOfOtherModsCannotBeRestoredSoItsFailureStillStopsTheJar() {
        ClassNode node = cls("com/example/Other", "java/lang/Object");
        CompatPassGuard1201 guard = new CompatPassGuard1201(List.of(node), new ArrayList<>());
        assertThrows(IllegalStateException.class, () -> guard.run(node, n -> {
            throw new IllegalStateException("x");
        }));
    }

    @Test
    void aResourcePassThatThrowsLeavesTheResourcesAsTheyWere() {
        Map<String, byte[]> resources = new LinkedHashMap<>();
        byte[] a = {1};
        resources.put("a.json", a);
        List<String> notes = new ArrayList<>();
        int answer = CompatPassGuard1201.runResources(resources, r -> {
            r.put("b.json", new byte[] {2});
            r.remove("a.json");
            throw new IllegalStateException("resource shape");
        }, notes);
        assertEquals(0, answer);
        assertEquals(List.of("a.json"), List.copyOf(resources.keySet()));
        assertTrue(resources.get("a.json") == a);
        assertTrue(notes.get(0).contains("resource shape"), notes.get(0));
    }
}
