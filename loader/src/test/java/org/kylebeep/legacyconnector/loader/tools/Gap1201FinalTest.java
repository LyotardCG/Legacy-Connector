package org.kylebeep.legacyconnector.loader.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A class that links but cannot be defined: it extends a class that is final on the host (a Forge class the layer renames to NeoForge's final one) or
 * overrides a final method. The survey lists both with the missing methods, so the jar does not count as linking.
 */
class Gap1201FinalTest {

    private static ClassNode cls(String name, String superName, int access, MethodNode... methods) {
        ClassNode n = new ClassNode();
        n.name = name;
        n.superName = superName;
        n.access = Opcodes.ACC_PUBLIC | access;
        n.interfaces = new ArrayList<>();
        n.methods.addAll(List.of(methods));
        return n;
    }

    private static MethodNode m(int access, String name, String desc) {
        return new MethodNode(access, name, desc, null, null);
    }

    @Test
    void extendingAFinalClassIsAGap() {
        ClassNode host = cls("net/neoforged/neoforge/fluids/FluidStack", "java/lang/Object", Opcodes.ACC_FINAL);
        ClassNode mod = cls("dev/example/MyStack", host.name, 0, m(Opcodes.ACC_PUBLIC, "<init>", "()V"));
        assertEquals(Set.of("net/neoforged/neoforge/fluids/FluidStack.<final class, extended by dev/example/MyStack>"),
                Gap1201.finalGaps(mod, List.of(host, mod), null));
    }

    @Test
    void overridingAFinalMethodAnywhereUpTheChainIsAGap() {
        ClassNode base = cls("net/minecraft/Base", "java/lang/Object", 0, m(Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "tick", "()V"),
                m(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "secret", "()V"), m(Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_STATIC, "make", "()V"),
                m(Opcodes.ACC_FINAL, "local", "()V"));
        ClassNode middle = cls("net/minecraft/Middle", base.name, 0);
        ClassNode mod = cls("dev/example/Sub", middle.name, 0, m(Opcodes.ACC_PUBLIC, "tick", "()V"), m(Opcodes.ACC_PUBLIC, "secret", "()V"),
                m(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make", "()V"), m(Opcodes.ACC_PUBLIC, "local", "()V"), m(Opcodes.ACC_PUBLIC, "tick", "(I)V"));
        // private and static finals are not overridden; a package-private one only from its own package; another descriptor is another method
        assertEquals(Set.of("net/minecraft/Base.tick()V<final, overridden by dev/example/Sub>"), Gap1201.finalGaps(mod, List.of(base, middle, mod), ""));
    }

    /** The layer opens the game's closed classes and final methods in the translated jar's access transformer: those are no gaps. */
    @Test
    void whatTheJarsAccessTransformerOpensIsNoGap() {
        ClassNode host = cls("net/neoforged/neoforge/fluids/FluidStack", "java/lang/Object", Opcodes.ACC_FINAL,
                m(Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "getAmount", "()I"), m(Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "isEmpty", "()Z"));
        ClassNode mod = cls("dev/example/MyStack", host.name, 0, m(Opcodes.ACC_PUBLIC, "getAmount", "()I"), m(Opcodes.ACC_PUBLIC, "isEmpty", "()Z"));
        String at = "# written by the layer\npublic-f net.neoforged.neoforge.fluids.FluidStack\r\npublic-f net.neoforged.neoforge.fluids.FluidStack getAmount()I # opened\n";
        assertEquals(Set.of("net/neoforged/neoforge/fluids/FluidStack.isEmpty()Z<final, overridden by dev/example/MyStack>"),
                Gap1201.finalGaps(mod, List.of(host, mod), at));
    }

    @Test
    void aPlainSubclassAndAMixinAreNoGaps() {
        ClassNode open = cls("net/minecraft/Open", "java/lang/Object", 0, m(Opcodes.ACC_PUBLIC, "tick", "()V"));
        ClassNode mod = cls("dev/example/Sub", open.name, 0, m(Opcodes.ACC_PUBLIC, "tick", "()V"));
        assertEquals(Set.of(), Gap1201.finalGaps(mod, List.of(open, mod), null));
        ClassNode fin = cls("net/minecraft/Closed", "java/lang/Object", Opcodes.ACC_FINAL);
        ClassNode mixin = cls("dev/example/mixin/ClosedMixin", fin.name, Opcodes.ACC_ABSTRACT);
        mixin.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;")));
        assertEquals(Set.of(), Gap1201.finalGaps(mixin, List.of(fin, mixin), null));
    }
}
