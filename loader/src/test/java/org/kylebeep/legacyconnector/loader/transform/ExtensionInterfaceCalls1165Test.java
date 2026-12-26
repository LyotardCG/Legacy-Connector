package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A hook Forge dropped, called through IForgeBlock or IForgeItem or a mod's own interface that extends one: the row's helper takes any receiver. */
class ExtensionInterfaceCalls1165Test {
    private static final String BLOCK = "net/neoforged/neoforge/common/extensions/IBlockExtension", ITEM = "net/neoforged/neoforge/common/extensions/IItemExtension";
    private static final String PROPERTIES = "net/neoforged/neoforge/client/extensions/common/IClientItemExtensions", W = "org/kylebeep/legacyconnector/";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;", STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String AT = "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;", SLOT = "Lnet/minecraft/world/entity/EquipmentSlot;";
    private static final String PICK = "(" + STATE + "Lnet/minecraft/world/phys/HitResult;Lnet/minecraft/world/level/BlockGetter;" + AT + ")" + STACK;
    private static final String REMOVED = "(" + STATE + "Lnet/minecraft/world/level/Level;" + AT + "ZLnet/minecraft/world/level/material/FluidState;)Z";
    private static final String TOOLS = "(" + STACK + ")Ljava/util/Set;", TEXTURE = "(" + STACK + "Lnet/minecraft/world/entity/Entity;" + SLOT + "Ljava/lang/String;)Ljava/lang/String;";
    private static final String MODEL = "(Lnet/minecraft/world/entity/LivingEntity;" + STACK + SLOT + "Lnet/minecraft/client/model/HumanoidModel;)Lnet/minecraft/client/model/Model;";

    /** What the call becomes in a default method of the mod's interface {@code test/Own}, which extends {@code forge}. */
    private static MethodInsnNode called(String version, String forge, boolean special, String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "ask", desc, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int slot = 1;
        Type[] args = Type.getArgumentTypes(desc);
        for (Type a : args) m.instructions.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), slot++));
        m.instructions.add(new MethodInsnNode(special ? Opcodes.INVOKESPECIAL : Opcodes.INVOKEINTERFACE, special ? forge : "test/Own", name, desc, true));
        m.instructions.add(new InsnNode(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN)));
        m.maxStack = m.maxLocals = args.length + 1;
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT;
        node.name = "test/Own";
        node.superName = "java/lang/Object";
        node.interfaces = List.of(forge);
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(version));
        return (MethodInsnNode) m.instructions.get(args.length + 1);
    }

    private static void goesTo(String helper, String version, String forge, boolean special, String name, String desc) {
        MethodInsnNode call = called(version, forge, special, name, desc);
        assertEquals(helper, call.owner.replace(W, "") + "." + call.name, version);
        assertEquals("(Ljava/lang/Object;" + desc.substring(1), call.desc, version + ": the receiver is no Block or Item to the verifier");
    }

    @Test
    void blockHooks() {
        String helper = "v1_16_5/migrate/ExtensionCalls1165.";
        for (String v : new String[] {"1.15.2", "1.16.5", "1.17.1"}) {
            goesTo(helper + "getPickBlock", v, BLOCK, false, "getPickBlock", PICK);
            goesTo(helper + "getPickBlockDefault", v, BLOCK, true, "getPickBlock", PICK);
            goesTo(helper + "removedByPlayer", v, BLOCK, false, "removedByPlayer", REMOVED);
            goesTo(helper + "removedByPlayerDefault", v, BLOCK, true, "removedByPlayer", REMOVED);
        }
    }

    @Test
    void itemHooks() {
        goesTo("v1_16_5/migrate/ExtensionCalls1165.getToolTypes", "1.16.5", ITEM, false, "getToolTypes", TOOLS);
        for (String v : new String[] {"1.16.5", "1.18.2", "1.20.1"}) {
            goesTo("v1_20_1/migrate/Round7ClientCompat.extensionArmorTexture", v, ITEM, false, "getArmorTexture", TEXTURE);
            goesTo("v1_20_1/migrate/Round7ClientCompat.extensionArmorTextureDefault", v, ITEM, true, "getArmorTexture", TEXTURE);
        }
    }

    @Test
    void armourModelOfAnotherItem() {
        MethodInsnNode call = called("1.18.2", PROPERTIES, false, "getBaseArmorModel", MODEL);
        assertEquals("getGenericArmorModel" + MODEL, call.name + call.desc);
        assertEquals(Opcodes.INVOKEINTERFACE, call.getOpcode());
    }
}
