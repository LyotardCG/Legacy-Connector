package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Round 10 (tag entry kinds): 1.16-1.18's Tag.ElementEntry, OptionalElementEntry, TagEntry and OptionalTagEntry are renamed onto TagEntries1182's
 * TagEntry subclasses; Tag.Entry.serializeTo and the Tag.Builder calls a list cannot declare (add, build, getUnresolvedEntries) reach its helpers.
 */
class TagEntries1182Test {
    private static final String E = "org/kylepitcock/legacyconnector/v1_18_2/migrate/TagEntries1182";
    private static final String B = "org/kylepitcock/legacyconnector/v1_18_2/migrate/TagBuilder1182";

    static MethodNode run(String source, java.util.function.Consumer<org.objectweb.asm.tree.InsnList> body) {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "f", "()V", null, null);
        body.accept(m.instructions);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 12;
        m.maxLocals = 4;
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Uses";
        node.superName = "java/lang/Object";
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        return node.methods.get(0);
    }

    static List<MethodInsnNode> calls(MethodNode m) {
        List<MethodInsnNode> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions.toArray()) if (in instanceof MethodInsnNode mi) out.add(mi);
        return out;
    }

    static MethodInsnNode virt(String owner, String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKEVIRTUAL, owner, name, desc, false);
    }

    @Test
    void theEntryKindsAreRenamedOntoTagEntrySubclasses() {
        for (String source : List.of("1.16.5", "1.17.1", "1.18.2")) {
            Mc1201Tables t = Mc1201Tables.forSource(source);
            assertEquals(E + "$ElementEntry", t.classes.get("net/minecraft/tags/Tag$ElementEntry"), source);
            assertEquals(E + "$OptionalElementEntry", t.classes.get("net/minecraft/tags/Tag$OptionalElementEntry"), source);
            assertEquals(E + "$TagRefEntry", t.classes.get("net/minecraft/tags/Tag$TagEntry"), source);
            assertEquals(E + "$OptionalTagEntry", t.classes.get("net/minecraft/tags/Tag$OptionalTagEntry"), source);
        }
    }

    @Test
    void serializeToAndTheBuilderCallsReachTheHelpers() {
        for (String source : List.of("1.16.5", "1.18.2")) {
            MethodNode m = run(source, l -> {
                l.add(virt("net/minecraft/tags/TagEntry", "serializeTo", "(Lcom/google/gson/JsonArray;)V"));
                l.add(virt(B, "add", "(Lnet/minecraft/tags/TagLoader$EntryWithSource;)L" + B + ";"));
                l.add(new InsnNode(Opcodes.POP));
                l.add(virt(B, "build", "(Ljava/util/function/Function;Ljava/util/function/Function;)Ljava/util/Optional;"));
                l.add(new InsnNode(Opcodes.POP));
                l.add(virt(B, "getUnresolvedEntries", "(Ljava/util/function/Function;Ljava/util/function/Function;)Ljava/util/stream/Stream;"));
                l.add(new InsnNode(Opcodes.POP));
            });
            List<String> names = new ArrayList<>();
            for (MethodInsnNode mi : calls(m)) {
                assertEquals(E, mi.owner, source + " " + mi.name);
                assertEquals(Opcodes.INVOKESTATIC, mi.getOpcode(), source + " " + mi.name);
                names.add(mi.name);
            }
            assertEquals(List.of("serializeTo", "add", "build", "getUnresolvedEntries"), names, source);
        }
    }
}
