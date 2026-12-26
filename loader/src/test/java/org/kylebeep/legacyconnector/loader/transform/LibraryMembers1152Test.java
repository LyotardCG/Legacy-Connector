package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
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
import org.objectweb.asm.tree.VarInsnNode;

/** Members library mods of 1.14 and 1.15 use: their own tag entries, state definitions with two-argument factories, a list's header click. */
class LibraryMembers1152Test {
    private static final String ENTRY = "net/minecraft/tags/TagEntry";
    private static final String STATES = "net/minecraft/world/level/block/state/StateDefinition";
    private static final String LIST = "net/minecraft/client/gui/components/AbstractSelectionList";

    private static ClassNode node(String name, String superName) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = name;
        node.superName = superName;
        return node;
    }

    private static MethodNode method(ClassNode node, String name, String desc, AbstractInsnNode... body) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        for (AbstractInsnNode in : body) m.instructions.add(in);
        m.maxStack = 8;
        m.maxLocals = 8;
        node.methods.add(m);
        return m;
    }

    private static void migrate(ClassNode node, String source) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
    }

    @Test
    void aTagEntryExtendsTheAdapterOfItsOwnVersion() {
        String own = "org/kylebeep/legacyconnector/v1_15_2/migrate/LegacyTagEntry1152";
        String later = "org/kylebeep/legacyconnector/v1_18_2/migrate/LegacyTagEntry1182";
        for (String[] c : new String[][] {{"1.14.4", own}, {"1.15.2", own}, {"1.16.5", later}, {"1.18.2", later}}) {
            ClassNode node = node("mod/Entry", "java/lang/Object");
            node.interfaces.add(ENTRY);
            MethodNode init = method(node, "<init>", "()V", new VarInsnNode(Opcodes.ALOAD, 0),
                    new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false), new InsnNode(Opcodes.RETURN));
            StageInterfaces.apply(node, c[0]);
            assertEquals(c[1], node.superName, c[0]);
            assertEquals(List.of(), node.interfaces, c[0]);
            assertEquals(c[1], ((MethodInsnNode) init.instructions.get(1)).owner, c[0]);
        }
    }

    @Test
    void aStateDefinitionOfAModGetsTheDefaultStateFunctionAndAFactoryWithTheCodec() {
        String factory = STATES + "$Factory";
        // the interface's own shape in 1.14.4 and 1.15.2 (AbstractStateHolder there, renamed before the rows are read)
        String old = "(Ljava/lang/Object;Lcom/google/common/collect/ImmutableMap;)Lnet/minecraft/world/level/block/state/StateHolder;";
        String state = "net/minecraft/world/level/block/state/BlockState";
        Handle metafactory = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;"
                        + "Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
        Handle ctor = new Handle(Opcodes.H_NEWINVOKESPECIAL, state, "<init>", "(Lnet/minecraft/world/level/block/Block;Lcom/google/common/collect/ImmutableMap;)V", false);
        for (String source : List.of("1.14.4", "1.15.2")) {
            ClassNode node = node("mod/States", STATES);
            MethodNode m = method(node, "<init>", "(Ljava/lang/Object;Ljava/util/Map;)V", new VarInsnNode(Opcodes.ALOAD, 0), new VarInsnNode(Opcodes.ALOAD, 1),
                    new InvokeDynamicInsnNode("create", "()L" + factory + ";", metafactory, Type.getMethodType(old), ctor,
                            Type.getMethodType("(Lnet/minecraft/world/level/block/Block;Lcom/google/common/collect/ImmutableMap;)L" + state + ";")),
                    new VarInsnNode(Opcodes.ALOAD, 2),
                    new MethodInsnNode(Opcodes.INVOKESPECIAL, STATES, "<init>", "(Ljava/lang/Object;L" + factory + ";Ljava/util/Map;)V", false),
                    new InsnNode(Opcodes.RETURN));
            migrate(node, source);
            MethodInsnNode call = Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode mi && mi.name.equals("<init>"))
                    .map(i -> (MethodInsnNode) i).findFirst().orElseThrow();
            assertEquals("(Ljava/util/function/Function;Ljava/lang/Object;L" + factory + ";Ljava/util/Map;)V", call.desc, source);
            InvokeDynamicInsnNode indy = (InvokeDynamicInsnNode) Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof InvokeDynamicInsnNode).findFirst().orElseThrow();
            assertEquals("(Ljava/lang/Object;Lit/unimi/dsi/fastutil/objects/Reference2ObjectArrayMap;Lcom/mojang/serialization/MapCodec;)Ljava/lang/Object;",
                    ((Type) indy.bsmArgs[0]).getDescriptor(), source);
            MethodNode adapter = node.methods.stream().filter(x -> x.name.equals(((Handle) indy.bsmArgs[1]).getName())).findFirst().orElseThrow();
            assertTrue(Arrays.stream(adapter.instructions.toArray()).anyMatch(i -> i instanceof MethodInsnNode mi && mi.owner.equals(state)
                    && mi.desc.equals("(Lnet/minecraft/world/level/block/Block;Lit/unimi/dsi/fastutil/objects/Reference2ObjectArrayMap;Lcom/mojang/serialization/MapCodec;)V")),
                    source + ": the adapter makes the state with 1.21.1's constructor");
        }
    }

    @Test
    void aListsHeaderClickAnswersInEveryLane() {
        for (String source : List.of("1.14.4", "1.15.2", "1.16.5", "1.18.2", "1.20.1")) {
            ClassNode node = node("mod/List", LIST);
            MethodNode m = method(node, "click", "()V", new VarInsnNode(Opcodes.ALOAD, 0), new InsnNode(Opcodes.ICONST_0), new InsnNode(Opcodes.ICONST_0),
                    new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "mod/List", "clickedHeader", "(II)V", false), new InsnNode(Opcodes.RETURN));
            migrate(node, source);
            MethodInsnNode call = (MethodInsnNode) Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).findFirst().orElseThrow();
            assertEquals("(II)Z", call.desc, source);
            assertEquals(Opcodes.POP, call.getNext().getOpcode(), source);

            ClassNode own = node("mod/OwnList", LIST);
            method(own, "clickedHeader", "(II)V", new InsnNode(Opcodes.RETURN));
            migrate(own, source);
            assertTrue(own.methods.stream().anyMatch(x -> x.name.equals("clickedHeader") && x.desc.equals("(II)Z")), source + ": the mod's header click is called");
        }
    }

    @Test
    void theBuilderAndRegistryRowsReachTheirHelpers() {
        String b = "org/kylebeep/legacyconnector/v1_18_2/migrate/TagBuilder1182";
        ClassNode node = node("mod/Uses", "java/lang/Object");
        MethodNode m = method(node, "f", "()V",
                new MethodInsnNode(Opcodes.INVOKEVIRTUAL, b, "add", "(Ljava/lang/Object;)L" + b + ";", false), new InsnNode(Opcodes.POP),
                new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ENTRY, "serializeTo", "(Lcom/google/gson/JsonArray;Ljava/util/function/Function;)V", false),
                new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETFIELD, b, "values", "Ljava/util/Set;"), new InsnNode(Opcodes.POP),
                new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETFIELD, "net/minecraft/core/MappedRegistry", "storage", "Lcom/google/common/collect/BiMap;"),
                new InsnNode(Opcodes.POP), new InsnNode(Opcodes.RETURN));
        migrate(node, "1.15.2");
        assertEquals(List.of("addValue", "serializeTo", "values", "storage"), Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode)
                .map(i -> ((MethodInsnNode) i).name).toList());
    }
}
