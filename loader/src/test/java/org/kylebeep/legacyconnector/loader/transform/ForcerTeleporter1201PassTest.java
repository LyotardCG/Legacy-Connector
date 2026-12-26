package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A mod's subclass of the game's portal forcer is a teleporter, as Forge's patch made it. */
class ForcerTeleporter1201PassTest {
    private static final String INFO = "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/server/level/ServerLevel;Ljava/util/function/Function;)"
            + "Lorg/kylebeep/legacyconnector/v1_20_1/migrate/LegacyPortalInfo;";

    private static ClassNode node(String superName, String called, String desc) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Portal";
        node.superName = superName;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, called, desc, null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, superName, called, desc, false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = m.maxLocals = 8;
        node.methods.add(m);
        return node;
    }

    private static MethodInsnNode call(ClassNode node) {
        return (MethodInsnNode) node.methods.get(0).instructions.getFirst();
    }

    @Test
    void aSubclassIsATeleporter() {
        ClassNode node = node(ForcerTeleporter1201Pass.FORCER, "getPortalInfo", INFO);
        assertEquals(2, ForcerTeleporter1201Pass.apply(node));
        assertEquals(List.of(ForcerTeleporter1201Pass.TELEPORTER), node.interfaces);
        // the super call stays one: the row of PortalForcer.getPortalInfo would ask the object again, without end
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource("1.16.5"));
        assertEquals(Opcodes.INVOKESPECIAL, call(node).getOpcode());
        assertEquals(ForcerTeleporter1201Pass.TELEPORTER, call(node).owner);
        assertEquals(true, call(node).itf);
        assertEquals(0, ForcerTeleporter1201Pass.apply(node));
    }

    @Test
    void itsOtherSuperCallsAndOtherClassesStay() {
        ClassNode node = node(ForcerTeleporter1201Pass.FORCER, "placeEntity", "(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;F)V");
        assertEquals(1, ForcerTeleporter1201Pass.apply(node));
        assertEquals(ForcerTeleporter1201Pass.FORCER, call(node).owner);
        assertEquals(0, ForcerTeleporter1201Pass.apply(node("java/lang/Object", "getPortalInfo", INFO)));
    }

    @Test
    void aMixinIsLeftAlone() {
        ClassNode node = node(ForcerTeleporter1201Pass.FORCER, "getPortalInfo", INFO);
        node.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false).visitEnd();
        assertEquals(0, ForcerTeleporter1201Pass.apply(node));
    }
}
