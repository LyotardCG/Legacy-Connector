package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A mod's pack class gets the 1.20.1 folder-name bridges also when it reaches PackResources through the mod's own types (a scripting mod's data packs). */
class PackPathsBridge1201Test implements Opcodes {
    private static ClassNode pack(String name, int access, String superName, String... interfaces) {
        ClassNode n = new ClassNode();
        n.name = name;
        n.access = access;
        n.superName = superName;
        n.interfaces = new java.util.ArrayList<>(List.of(interfaces));
        MethodNode get = new MethodNode(ACC_PUBLIC, "getResource", PackPaths1201.GET_DESC, null, null);
        get.instructions.add(new InsnNode(ACONST_NULL));
        get.instructions.add(new InsnNode(ARETURN));
        MethodNode list = new MethodNode(ACC_PUBLIC, "listResources", PackPaths1201.LIST_DESC, null, null);
        list.instructions.add(new InsnNode(RETURN));
        n.methods.add(get);
        n.methods.add(list);
        return n;
    }

    private static List<String> names(ClassNode n) {
        return n.methods.stream().map(m -> m.name).toList();
    }

    @Test
    void anAbstractPackBehindTheModsOwnInterfaceIsBridged() {
        // an abstract generated pack implements the mod's own pack interface, which extends PackResources
        Map<String, String[]> own = Map.of("m/OwnPackInterface", new String[] {"java/lang/Object", PackPaths1201.PACK});
        ClassNode n = pack("m/GeneratedPack", ACC_PUBLIC | ACC_ABSTRACT, "java/lang/Object", "m/OwnPackInterface");
        assertEquals(2, PackPaths1201.apply(n, own));
        assertTrue(names(n).containsAll(List.of("mcc$getResource0", "mcc$listResources0", "getResource", "listResources")), names(n).toString());
    }

    @Test
    void aPackOnlyBelowAVanillaPackClassIsLeftAlone() {
        // a mod pack over its own translated jar (extends vanilla's AbstractPackResources): its files already have the 1.21.1 names
        ClassNode n = pack("m/JarPack", ACC_PUBLIC, "net/minecraft/server/packs/AbstractPackResources");
        assertEquals(0, PackPaths1201.apply(n, Map.of()));
    }
}
