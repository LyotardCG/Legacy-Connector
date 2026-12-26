package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.HostIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** An overwrite whose move to the 1.21.1 method fails is lost alone, and reported. */
class OverwriteContained1201Test {
    @Test
    void theOverwriteGoesAndTheJarStays() {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "mod/Mixin";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "changed", "(I)V", null, null), plain = new MethodNode(Opcodes.ACC_PUBLIC, "plain", "()V", null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        plain.instructions.add(new InsnNode(Opcodes.RETURN));
        m.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Overwrite;")));
        c.methods.add(m);
        c.methods.add(plain);
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return true; }
            public List<String> allSupers(String owner) { throw new NumberFormatException("2+3"); }
            public Lookup methods(String owner, String name) { return new Lookup(List.of("()V"), List.of("()V"), true); }
            public Boolean isStatic(String owner, String name, String d) { return false; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertEquals(1, Mixin1201.removeUnlocatedOverwrites(c, List.of("net/minecraft/Target"), idx, st));
        assertEquals(List.of(plain), c.methods);
        assertEquals(1, st.repair.dropped);
        assertTrue(st.repair.droppedTargets.get(0).contains("moving it there failed"), st.repair.droppedTargets.toString());
    }
}
