package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The rows of call-redirects.tsv for calls that name a mod's own class (the compiler writes the class the code is in, not the one that declares the method). */
class InheritedRedirectsTest implements Opcodes {
    private static final String S = "legacyconnector/v1_12_2/net/minecraft/";
    private static final String ENTITY = S + "entity/Entity", BLOCK = S + "block/Block", ITEM = S + "item/Item", TILE = S + "tileentity/TileEntity";
    private static final String SOUND = "(Ljava/lang/String;FF)V";
    private static final String DROPS = "(L" + S + "world/IBlockAccess;L" + S + "util/math/BlockPos;L" + S + "block/state/IBlockState;I)Ljava/util/List;";
    private static final String SUBS = "(L" + ITEM + ";L" + S + "creativetab/CreativeTabs;Ljava/util/List;)V";
    private static final String MAPPING = "(Ljava/lang/Class;Ljava/lang/String;)V";

    /** {@code peer/Base} is a class of another jar. */
    private static Hierarchy hierarchy() {
        Map<String, ClassInfo> shim = new HashMap<>();
        for (String c : List.of(ENTITY, BLOCK, ITEM, TILE, S + "creativetab/CreativeTabs", S + "util/NonNullList")) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        return new Hierarchy(new ShimIndex(shim), null, Map.of("peer/Base", new ClassInfo("peer/Base", ENTITY, List.of(), ACC_PUBLIC)), LegacyVersion.V1_12_2);
    }

    private static void mod(Hierarchy h, String name, String sup, List<String> interfaces, String... methods) {
        ClassInfo c = new ClassInfo(name, sup, interfaces, ACC_PUBLIC);
        for (String m : methods) c.methods.put(m, ACC_PUBLIC);
        h.addLocal(c);
    }

    /** The call after the pass, as "opcode owner.name". */
    private static String redirected(Hierarchy h, int opcode, String owner, String name, String desc) {
        ClassNode node = new ClassNode();
        node.name = "mod/Caller";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC, "run", "()V", null, null);
        MethodInsnNode call = new MethodInsnNode(opcode, owner, name, desc, opcode == INVOKEINTERFACE);
        m.instructions.add(call);
        node.methods.add(m);
        int n = ForwardRedirects.apply(node, LegacyVersion.V1_8_9, h);
        assertEquals(call.name.equals(name) && call.owner.equals(owner) ? 0 : 1, n);
        return call.getOpcode() + " " + call.owner.substring(call.owner.lastIndexOf('/') + 1) + "." + call.name;
    }

    @Test
    void aMethodTheModClassInheritsFromTheGameIsRedirected() {
        Hierarchy h = hierarchy();
        mod(h, "mod/Dart", ENTITY, List.of());
        mod(h, "mod/FastDart", "mod/Dart", List.of());
        mod(h, "mod/OfPeer", "peer/Base", List.of());
        for (String owner : List.of("mod/Dart", "mod/FastDart", "peer/Base", "mod/OfPeer"))
            assertEquals(INVOKESTATIC + " Redirects189.playSound", redirected(h, INVOKEVIRTUAL, owner, "playSound", SOUND), owner);
    }

    @Test
    void aMethodAModClassOnTheWayDeclaresIsTheMods() {
        Hierarchy h = hierarchy();
        mod(h, "mod/Loud", ENTITY, List.of(), "playSound" + SOUND);
        mod(h, "mod/Louder", "mod/Loud", List.of());
        mod(h, "mod/Speaker", null, List.of(), "playSound" + SOUND);
        mod(h, "mod/WithSpeaker", ENTITY, List.of("mod/Speaker"));
        for (String owner : List.of("mod/Loud", "mod/Louder", "mod/WithSpeaker"))
            assertEquals(INVOKEVIRTUAL + owner.replace("mod/", " ") + ".playSound", redirected(h, INVOKEVIRTUAL, owner, "playSound", SOUND), owner);
        mod(h, "mod/OtherShape", ENTITY, List.of(), "playSound(Ljava/lang/String;)V"); // an overload is another method
        assertEquals(INVOKESTATIC + " Redirects189.playSound", redirected(h, INVOKEVIRTUAL, "mod/OtherShape", "playSound", SOUND));
    }

    @Test
    void anUnknownClassOnTheWayLeavesTheCall() {
        Hierarchy h = hierarchy();
        mod(h, "mod/OfAbsent", "absent/Base", List.of());
        mod(h, "mod/WithAbsent", ENTITY, List.of("absent/Api"));
        assertEquals(INVOKEVIRTUAL + " OfAbsent.playSound", redirected(h, INVOKEVIRTUAL, "mod/OfAbsent", "playSound", SOUND));
        assertEquals(INVOKEVIRTUAL + " WithAbsent.playSound", redirected(h, INVOKEVIRTUAL, "mod/WithAbsent", "playSound", SOUND));
    }

    @Test
    void anOverrideFurtherDownStaysReachable() {
        Hierarchy h = hierarchy();
        mod(h, "mod/Dart", ENTITY, List.of());
        mod(h, "mod/QuietDart", "mod/Dart", List.of(), "playSound" + SOUND);
        assertEquals(INVOKEVIRTUAL + " Dart.playSound", redirected(h, INVOKEVIRTUAL, "mod/Dart", "playSound", SOUND));
        // the override of a bridged method has the shape the helper calls
        mod(h, "mod/BaseItem", ITEM, List.of());
        mod(h, "mod/Wand", "mod/BaseItem", List.of(), "getSubItems" + SUBS);
        assertEquals(INVOKESTATIC + " Redirects189.getSubItems", redirected(h, INVOKEVIRTUAL, "mod/BaseItem", "getSubItems", SUBS));
    }

    @Test
    void aSuperCallThroughAModClassReachesTheGamesDefault() {
        Hierarchy h = hierarchy();
        mod(h, "mod/BaseBlock", BLOCK, List.of());
        mod(h, "mod/Machine", "mod/BaseBlock", List.of(), "getDrops" + DROPS);
        assertEquals(INVOKESTATIC + " Redirects1112.superDrops", redirected(h, INVOKESPECIAL, "mod/BaseBlock", "getDrops", DROPS));
        assertEquals(INVOKESPECIAL + " Machine.getDrops", redirected(h, INVOKESPECIAL, "mod/Machine", "getDrops", DROPS));
    }

    @Test
    void aStaticMethodInheritedFromTheGameIsRedirected() {
        Hierarchy h = hierarchy();
        mod(h, "mod/Tile", TILE, List.of());
        mod(h, "mod/OwnTile", TILE, List.of(), "addMapping" + MAPPING);
        assertEquals(INVOKESTATIC + " Redirects194.addMapping", redirected(h, INVOKESTATIC, "mod/Tile", "addMapping", MAPPING));
        assertEquals(INVOKESTATIC + " OwnTile.addMapping", redirected(h, INVOKESTATIC, "mod/OwnTile", "addMapping", MAPPING));
    }
}
