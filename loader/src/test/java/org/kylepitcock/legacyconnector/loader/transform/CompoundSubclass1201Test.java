package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mod's subclass of the (now final) compound ingredient that opened its constructor and added a factory
 * ({@code static Sub of(Ingredient...)}): built through NeoForge's factory, and typed as {@code Ingredient} wherever the jar names it.
 */
class CompoundSubclass1201Test {
    private static final String SUB = "mod/Recipes$PublicCompoundIngredient";
    private static final String INGREDIENT = "net/minecraft/world/item/crafting/Ingredient";
    private static final String OF = "([L" + INGREDIENT + ";)L" + SUB + ";";

    /** The subclass: a list constructor calling the compound's, and {@code of(parts)} returning {@code new Sub(Arrays.asList(parts))}. */
    private static ClassNode subclass() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = SUB;
        node.superName = CallRewrites1201.COMPOUND;
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "(Ljava/util/List;)V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, CallRewrites1201.COMPOUND, "<init>", "(Ljava/util/List;)V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(init);
        MethodNode of = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_VARARGS, "of", OF, null, null);
        of.instructions.add(new TypeInsnNode(Opcodes.NEW, SUB));
        of.instructions.add(new InsnNode(Opcodes.DUP));
        of.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        of.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/util/Arrays", "asList", "([Ljava/lang/Object;)Ljava/util/List;", false));
        of.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, SUB, "<init>", "(Ljava/util/List;)V", false));
        of.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(of);
        return node;
    }

    /** A caller: {@code Ingredient make(Ingredient[] parts) { return (Sub) Sub.of(parts); }} with a frame naming the subclass. */
    private static ClassNode caller() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.name = "mod/Recipes";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "make", "([L" + INGREDIENT + ";)L" + INGREDIENT + ";", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SUB, "of", OF, false));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, SUB));
        m.instructions.add(new FrameNode(Opcodes.F_FULL, 1, new Object[] {"[L" + INGREDIENT + ";"}, 1, new Object[] {SUB}));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(m);
        return node;
    }

    private static <T extends AbstractInsnNode> T find(MethodNode m, Class<T> type) {
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) if (type.isInstance(in)) return type.cast(in);
        return null;
    }

    @Test
    void theFactoryBuildsThroughNeoForgeAndAnswersAnIngredient() {
        ClassNode sub = subclass();
        CallRewrites1201.apply(sub, Set.of(SUB));
        CallRewrites1201.retypeCompoundSubclasses(sub, Set.of(SUB));
        assertEquals("java/lang/Object", sub.superName, "a final record cannot be extended");
        MethodNode of = sub.methods.get(1);
        assertEquals("([L" + INGREDIENT + ";)L" + INGREDIENT + ";", of.desc);
        MethodInsnNode built = null;
        for (AbstractInsnNode in = of.instructions.getFirst(); in != null; in = in.getNext()) {
            assertFalse(in instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW, "the subclass is no longer built");
            if (in instanceof MethodInsnNode c && c.name.equals("compoundIngredient")) built = c;
        }
        assertEquals(CallRewrites1201.HELPERS, built.owner);
        MethodInsnNode superCall = find(sub.methods.get(0), MethodInsnNode.class);
        assertEquals("java/lang/Object", superCall.owner);
        assertEquals("()V", superCall.desc);
    }

    @Test
    void callersSeeAnIngredient() {
        ClassNode caller = caller();
        CallRewrites1201.retypeCompoundSubclasses(caller, Set.of(SUB));
        MethodNode m = caller.methods.get(0);
        MethodInsnNode call = find(m, MethodInsnNode.class);
        assertEquals(SUB, call.owner, "the static factory stays on the subclass");
        assertEquals("([L" + INGREDIENT + ";)L" + INGREDIENT + ";", call.desc);
        assertEquals(INGREDIENT, find(m, TypeInsnNode.class).desc);
        assertEquals(List.of(INGREDIENT), find(m, FrameNode.class).stack);
    }

    /**
     * The subclass is a library's (another jar of the set) and only its dependent calls it: the dependent's call must take the library's retyped
     * factory, not keep the subclass's signature the library no longer has (Mantle's CompoundIngredient.from, called by Tinkers' Construct).
     */
    @Test
    void aDependentOfALibrarysSubclassSeesTheSameFactory() {
        ClassNode library = subclass();
        CallRewrites1201.retypeCompoundSubclasses(library, Set.of(SUB));
        ClassNode dependent = caller();
        java.util.function.Predicate<String> fromPeers = SUB::equals;
        CallRewrites1201.retypeCompoundSubclasses(dependent, fromPeers);
        assertEquals(library.methods.get(1).desc, find(dependent.methods.get(0), MethodInsnNode.class).desc);
    }
}
