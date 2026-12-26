package org.kylebeep.legacyconnector.loader.synth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** A synthesized vanilla item class of the numeric-id versions claims the id its constructor takes: a mod's subclass was never registered without it (#665). */
class SynthIdConstructorTest implements Opcodes {
    private static List<String> constructorCalls(LegacyVersion version, String ctor) {
        String item = version.linkPrefix() + "net/minecraft/item/Item", facade = version.shimPrefix() + "facade/net/minecraft/item/Item";
        Map<String, ClassInfo> shim = new HashMap<>();
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        ClassInfo i = new ClassInfo(item, "java/lang/Object", List.of(), ACC_PUBLIC);
        i.methods.put("<init>()V", ACC_PUBLIC);
        shim.put(item, i);
        ClassInfo f = new ClassInfo(facade, "java/lang/Object", List.of(), ACC_PUBLIC);
        f.methods.put("mcc$claimId(L" + item + ";I)V", ACC_PUBLIC | ACC_STATIC);
        shim.put(facade, f);
        String firework = version.synthPrefix() + "net/minecraft/item/ItemFirework";
        SynthDemand demand = new SynthDemand();
        demand.addClass(firework);
        demand.add(firework, SynthDemand.Kind.CONSTRUCTOR, "<init>", ctor);
        byte[] b = new SynthJarBuilder(version, new ShimIndex(shim), SynthIdConstructorTest.class.getClassLoader(), demand).build().get(firework);
        ClassNode node = new ClassNode();
        new ClassReader(b).accept(node, 0);
        List<String> out = new ArrayList<>();
        for (var m : node.methods) {
            if (!m.name.equals("<init>") || !m.desc.equals(ctor)) continue;
            for (AbstractInsnNode n : m.instructions) if (n instanceof MethodInsnNode c) out.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name + c.desc.replaceAll("L[^;]*/", "L"));
        }
        return out;
    }

    @Test void theIdIsClaimedAfterTheSuperConstructor() {
        for (LegacyVersion v : List.of(LegacyVersion.V1_4_7, LegacyVersion.V1_5_2, LegacyVersion.V1_6_4)) {
            assertEquals(List.of("Item.<init>()V", "Item.mcc$claimId(LItem;I)V"), constructorCalls(v, "(I)V"), v.toString());
        }
    }

    @Test void aVersionWithoutIdsKeepsItsConstructor() {
        assertEquals(List.of("Item.<init>()V"), constructorCalls(LegacyVersion.V1_7_10, "()V"));
    }
}
