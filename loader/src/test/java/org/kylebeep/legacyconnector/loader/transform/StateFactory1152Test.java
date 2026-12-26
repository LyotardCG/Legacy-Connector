package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mod that builds states of its own ({@code new StateContainer.Builder(block)...create(BlockState::new)}). The factory's {@code create} answered an
 * {@code AbstractStateHolder} up to 1.15.2 (its erased type; {@code StateHolder} by the time the rows are read), {@code Object} since 1.16.
 */
class StateFactory1152Test {
    private static final String STATE = "net/minecraft/world/level/block/state/", BLOCK = "Lnet/minecraft/world/level/block/Block;";

    @Test
    void theConstructorOfAStateIsAFactory() {
        for (String version : new String[] {"1.14.4", "1.15.2"}) {
            ClassNode node = new ClassNode();
            node.version = Opcodes.V1_8;
            node.access = Opcodes.ACC_PUBLIC;
            node.name = "test/Frames";
            node.superName = "java/lang/Object";
            Handle factory = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory", "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;"
                    + "Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
            InvokeDynamicInsnNode indy = new InvokeDynamicInsnNode("create", "()L" + STATE + "StateDefinition$Factory;", factory,
                    Type.getMethodType("(Ljava/lang/Object;Lcom/google/common/collect/ImmutableMap;)L" + STATE + "StateHolder;"),
                    new Handle(Opcodes.H_NEWINVOKESPECIAL, STATE + "BlockState", "<init>", "(" + BLOCK + "Lcom/google/common/collect/ImmutableMap;)V", false),
                    Type.getMethodType("(" + BLOCK + "Lcom/google/common/collect/ImmutableMap;)L" + STATE + "BlockState;"));
            MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "factory", "()L" + STATE + "StateDefinition$Factory;", null, null);
            m.instructions.add(indy);
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            m.maxStack = 1;
            node.methods.add(m);
            Mc1201Hierarchy h = new Mc1201Hierarchy();
            h.add(node);
            Mc1201Tables tables = Mc1201Tables.forSource(version);
            Random1182Pass.apply(node, h, tables.calls.keySet(), tables);
            Mc1201Migration.apply(node, h, tables);

            String now = "(Ljava/lang/Object;Lit/unimi/dsi/fastutil/objects/Reference2ObjectArrayMap;Lcom/mojang/serialization/MapCodec;)Ljava/lang/Object;";
            assertEquals(Type.getMethodType(now), indy.bsmArgs[0], version);
            Handle to = (Handle) indy.bsmArgs[1];
            MethodNode adapter = null;
            for (MethodNode a : node.methods) if (a.name.equals(to.getName()) && a.desc.equals(to.getDesc())) adapter = a;
            assertNotNull(adapter, version);
            String made = null;
            for (AbstractInsnNode i : adapter.instructions) if (i instanceof MethodInsnNode c && c.name.equals("<init>")) made = c.owner + c.desc;
            // the constructor 1.21.1 has
            assertTrue((STATE + "BlockState(" + BLOCK + "Lit/unimi/dsi/fastutil/objects/Reference2ObjectArrayMap;Lcom/mojang/serialization/MapCodec;)V").equals(made), version + " " + made);
        }
    }
}
