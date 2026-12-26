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
import org.kylebeep.legacyconnector.loader.synth.SynthDemand;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** The no-argument constructor Forge gave every event class: an event extending another mod's event links against the parent's (#720). */
class ForgeEventConstructorsLinkTest implements Opcodes {
    private static final String EVENT = "legacyconnector/v1_12_2/net/minecraftforge/fml/common/eventhandler/Event";

    private static ClassInfo info(String name, String sup, String constructor) {
        ClassInfo c = new ClassInfo(name, sup, List.of(), ACC_PUBLIC);
        c.methods.put("<init>" + constructor, ACC_PUBLIC);
        return c;
    }

    private static int errorsOfASubclass(Map<String, ClassInfo> peers) {
        Map<String, ClassInfo> shim = new HashMap<>();
        shim.put(EVENT, info(EVENT, "java/lang/Object", "()V"));
        Hierarchy h = new Hierarchy(new ShimIndex(shim), ForgeEventConstructorsLinkTest.class.getClassLoader(), peers, LegacyVersion.V1_12_2);
        ClassNode node = new ClassNode();
        node.version = V1_8;
        node.access = ACC_PUBLIC;
        node.name = "addon/ClientEvent";
        node.superName = "base/ResearchEvent$Knowledge";
        MethodNode own = new MethodNode(ACC_PUBLIC, "<init>", "(I)V", null, null);
        own.visitVarInsn(ALOAD, 0);
        own.visitVarInsn(ILOAD, 1);
        own.visitMethodInsn(INVOKESPECIAL, node.superName, "<init>", "(I)V", false);
        own.visitInsn(RETURN);
        own.visitMaxs(2, 2);
        node.methods.add(own);
        h.addLocal(ClassInfo.of(node));
        ForgeEventConstructors.apply(node, h, EVENT);
        assertTrue(ClassInfo.of(node).hasMethod("<init>", "()V"));
        LinkReport report = new LinkReport();
        ShimLinker.apply(node, h, report, new SynthDemand());
        return report.errorCount();
    }

    @Test
    void theParentsInAnotherJarHaveTheConstructorAfterTheirOwnTranslation() {
        assertEquals(0, errorsOfASubclass(Map.of(
                "base/ResearchEvent", info("base/ResearchEvent", EVENT, "(I)V"),
                "base/ResearchEvent$Knowledge", info("base/ResearchEvent$Knowledge", "base/ResearchEvent", "(I)V"))));
    }

    @Test
    void aConstructorTheParentReallyLacksIsStillReported() {
        assertEquals(1, errorsOfASubclass(Map.of(
                "base/ResearchEvent", info("base/ResearchEvent", EVENT, "(I)V"),
                "base/ResearchEvent$Knowledge", info("base/ResearchEvent$Knowledge", "base/ResearchEvent", "(J)V"))));
    }
}
