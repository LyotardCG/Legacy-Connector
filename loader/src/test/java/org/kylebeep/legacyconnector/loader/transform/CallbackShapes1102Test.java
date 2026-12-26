package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Callbacks a mod implements in their 1.10 shape, called by the shim in the 1.12 one: a registry's add callback, an inventory's change listener. */
class CallbackShapes1102Test implements Opcodes {
    private static final String S = "legacyconnector/v1_12_2/", REG = S + "net/minecraftforge/registries/";
    private static final String CALLBACK = REG + "IForgeRegistry$AddCallback", INTERNAL = REG + "IForgeRegistryInternal", ENTRY = REG + "IForgeRegistryEntry", MANAGER = REG + "RegistryManager";
    private static final String LISTENER = S + "net/minecraft/inventory/IInventoryChangedListener", INVENTORY = S + "net/minecraft/inventory/IInventory", BASIC = S + "net/minecraft/inventory/InventoryBasic";

    private static Hierarchy hierarchy() {
        Map<String, ClassInfo> shim = new HashMap<>();
        for (String itf : List.of(CALLBACK, INTERNAL, ENTRY, LISTENER, INVENTORY)) shim.put(itf, new ClassInfo(itf, "java/lang/Object", List.of(), ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT));
        shim.put(MANAGER, new ClassInfo(MANAGER, "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put(BASIC, new ClassInfo(BASIC, "java/lang/Object", List.of(INVENTORY), ACC_PUBLIC));
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        return new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_12_2);
    }

    /** A mod class that implements the interface with one empty method. */
    private static ClassNode mod(String itf, String name, String desc) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Thing";
        n.superName = "java/lang/Object";
        n.interfaces = new ArrayList<>(List.of(itf));
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        return n;
    }

    private static List<String> body(ClassNode n, String name, String desc) {
        MethodNode m = n.methods.stream().filter(x -> x.name.equals(name) && x.desc.equals(desc)).findFirst().orElse(null);
        assertNotNull(m, name + desc);
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (i instanceof MethodInsnNode c) out.add(c.owner + "." + c.name + c.desc);
            else if (i instanceof VarInsnNode v) out.add((v.getOpcode() == ILOAD ? "iload " : "aload ") + v.var);
            else if (i instanceof TypeInsnNode t) out.add("cast " + t.desc);
        }
        return out;
    }

    @Test void aRegistrysAddCallbackIsHandedTheEntryItsIdAndTheSlaveMaps() {
        String old = "(L" + ENTRY + ";ILjava/util/Map;)V", now = "(L" + INTERNAL + ";L" + MANAGER + ";IL" + ENTRY + ";L" + ENTRY + ";)V";
        for (LegacyVersion v : List.of(LegacyVersion.V1_10_2, LegacyVersion.V1_9_4)) {
            Hierarchy h = hierarchy();
            ClassNode n = mod(CALLBACK, "onAdd", old);
            h.addLocal(ClassInfo.of(n));
            assertEquals(1, BridgeMethods.apply(n, h, v), v.id());
            assertEquals(List.of("aload 0", "aload 4", "iload 3", "aload 1", "org/kylebeep/legacyconnector/v1_11_2/bridge/Redirects1112.slaveMaps(Ljava/lang/Object;)Ljava/util/Map;",
                    "mod/Thing.onAdd" + old), body(n, "onAdd", now));
        }
    }

    @Test void anInventorysListenerIsHandedTheInventoryBasic() {
        String old = "(L" + BASIC + ";)V", now = "(L" + INVENTORY + ";)V";
        for (LegacyVersion v : List.of(LegacyVersion.V1_10_2, LegacyVersion.V1_9_4, LegacyVersion.V1_8_9)) {
            Hierarchy h = hierarchy();
            ClassNode n = mod(LISTENER, "onInventoryChanged", old);
            h.addLocal(ClassInfo.of(n));
            assertEquals(1, BridgeMethods.apply(n, h, v), v.id());
            assertEquals(List.of("aload 0", "aload 1", "cast " + BASIC, "mod/Thing.onInventoryChanged" + old), body(n, "onInventoryChanged", now));
        }
        ClassNode later = mod(LISTENER, "onInventoryChanged", old);
        Hierarchy h = hierarchy();
        h.addLocal(ClassInfo.of(later));
        assertEquals(0, BridgeMethods.apply(later, h, LegacyVersion.V1_11_2));
    }
}
