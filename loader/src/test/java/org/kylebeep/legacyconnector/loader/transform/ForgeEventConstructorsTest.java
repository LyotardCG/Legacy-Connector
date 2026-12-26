package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** Forge gave every event class a no-arg constructor; an event of one mod that extends an event of another mod's jar calls that one. */
class ForgeEventConstructorsTest implements Opcodes {
    private static final String EVENT = "legacy/Event";

    private static ClassInfo event(String name, String superName, String constructor) {
        ClassInfo info = new ClassInfo(name, superName, List.of(), ACC_PUBLIC);
        info.methods.put("<init>" + constructor, ACC_PUBLIC);
        return info;
    }

    @Test
    void theConstructorAnotherJarsEventReceivesLinks() {
        Map<String, ClassInfo> shim = new HashMap<>(Map.of(EVENT, event(EVENT, "java/lang/Object", "()V")));
        Map<String, ClassInfo> peers = Map.of("lib/Research", event("lib/Research", EVENT, "(I)V"), "lib/Knowledge", event("lib/Knowledge", "lib/Research", "(II)V"));
        Hierarchy h = new Hierarchy(new ShimIndex(shim), getClass().getClassLoader(), peers, LegacyVersion.V1_12_2);
        ClassNode node = new ClassNode();
        node.version = V1_8;
        node.access = ACC_PUBLIC;
        node.name = "mod/ClientKnowledge";
        node.superName = "lib/Knowledge";
        h.addLocal(ClassInfo.of(node));
        assertEquals(Hierarchy.Lookup.MISSING_MEMBER, h.resolveMethod("lib/Knowledge", "<init>", "()V"));

        ForgeEventConstructors.apply(node, h, EVENT);

        assertTrue(node.methods.stream().anyMatch(m -> m.name.equals("<init>") && m.desc.equals("()V")));
        assertEquals(Hierarchy.Lookup.FOUND, h.resolveMethod("lib/Knowledge", "<init>", "()V"), "the constructor the other jar's translation adds");
        assertEquals(Hierarchy.Lookup.MISSING_MEMBER, h.resolveMethod("lib/Knowledge", "<init>", "(J)V"));
    }
}
