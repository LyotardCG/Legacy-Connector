package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.synth.SynthDemand;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** A shim member of a library type, asked for with the type of the library's own jar, links to the shim's member and is converted. */
class LibraryTwinLinkTest implements Opcodes {
    private static final String P7 = "legacyconnector/v1_7_10/";
    private static final String REAL = "codechicken/lib/config/ConfigTag";
    private static final String OPTION = P7 + "codechicken/nei/config/Option";

    private static ClassInfo cls(String name, String sup) {
        return new ClassInfo(name, sup, List.of(), ACC_PUBLIC);
    }

    private static List<String> link(String owner, boolean field) {
        Map<String, ClassInfo> shim = new HashMap<>();
        ClassInfo option = cls(OPTION, "java/lang/Object");
        option.methods.put("getTag()L" + P7 + REAL + ";", ACC_PUBLIC);
        option.fields.put("config:L" + P7 + REAL + ";", ACC_PUBLIC);
        for (ClassInfo c : List.of(cls("java/lang/Object", null), cls(P7 + REAL, "java/lang/Object"), option)) shim.put(c.name, c);
        Hierarchy h = new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_7_10);
        ClassInfo own = cls("mod/Dumper", OPTION);
        h.addLocal(own);

        ClassNode n = new ClassNode();
        n.version = V1_6;
        n.access = ACC_PUBLIC;
        n.name = "mod/Sample";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "tag", "(L" + owner + ";)L" + REAL + ";", null, null);
        n.methods.add(m);
        m.visitVarInsn(ALOAD, 0);
        if (field) m.visitFieldInsn(GETFIELD, owner, "config", "L" + REAL + ";");
        else m.visitMethodInsn(INVOKEVIRTUAL, owner, "getTag", "()L" + REAL + ";", false);
        m.visitInsn(ARETURN);
        h.addLocal(ClassInfo.of(n));
        SynthDemand demand = new SynthDemand();
        ShimLinker.apply(n, h, new LinkReport(), demand);

        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (i instanceof MethodInsnNode c) out.add(c.name + c.desc);
            else if (i instanceof FieldInsnNode f) out.add(f.name + ":" + f.desc);
            else if (i instanceof TypeInsnNode t) out.add("cast " + t.desc);
        }
        return out;
    }

    private static final String TO = "to(Ljava/lang/Object;Ljava/lang/Class;)Ljava/lang/Object;";

    @Test
    void aCallIsLinkedAndConverted() {
        assertEquals(List.of("getTag()L" + P7 + REAL + ";", TO, "cast " + REAL), link(OPTION, false));
    }

    @Test
    void aCallOnTheModsOwnSubclassToo() {
        assertEquals(List.of("getTag()L" + P7 + REAL + ";", TO, "cast " + REAL), link("mod/Dumper", false));
    }

    @Test
    void aFieldReadIsLinkedAndConverted() {
        assertEquals(List.of("config:L" + P7 + REAL + ";", TO, "cast " + REAL), link(OPTION, true));
    }

    @Test
    void onlyTheSameTypeOfALibraryIsATwin() {
        assertTrue(LibraryTwinLink.isTwin(P7 + REAL, REAL));
        assertTrue(LibraryTwinLink.isTwin(P7 + REAL, "relocated/" + REAL));
        assertFalse(LibraryTwinLink.isTwin(P7 + REAL, "codechicken/lib/config/ConfigFile"));
        assertFalse(LibraryTwinLink.isTwin(P7 + "net/minecraft/item/ItemStack", "net/minecraft/item/ItemStack"));
    }
}
