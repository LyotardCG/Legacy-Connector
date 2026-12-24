package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Stage C (1.19.2 to 1.20.1): 1.19.3 gave the cooking recipe constructor ({@code SimpleCookingSerializer.CookieBaker.create}) a book category as its
 * third parameter. A factory written against the older six-parameter method (a lambda or {@code Recipe::new}) must still implement the new method, or
 * the serializer throws AbstractMethodError when a recipe is read.
 */
class CookingFactoryLambda1192Test {
    // a jar of 1.19.2 or older is renamed to the host names in one pass, so the lambda already returns stage D's stand-in of CookieBaker
    private static final String BAKER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyCookieBaker";
    private static final String RECIPE = "net/minecraft/world/item/crafting/AbstractCookingRecipe";
    private static final String OLD = "(Lnet/minecraft/resources/ResourceLocation;Ljava/lang/String;Lnet/minecraft/world/item/crafting/Ingredient;"
            + "Lnet/minecraft/world/item/ItemStack;FI)L" + RECIPE + ";";
    private static final String NEW = "(Lnet/minecraft/resources/ResourceLocation;Ljava/lang/String;Lnet/minecraft/world/item/crafting/CookingBookCategory;"
            + "Lnet/minecraft/world/item/crafting/Ingredient;Lnet/minecraft/world/item/ItemStack;FI)L" + RECIPE + ";";

    @Test
    void oldFactoryReferenceGetsTheCategoryShapedMethod() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Recipes";
        node.superName = "java/lang/Object";
        // static CookieBaker factory() { return ModRecipe::new; }  (the mod's recipe constructor keeps the 1.19.2 parameters)
        String ctor = OLD.substring(0, OLD.indexOf(')') + 1) + "V";
        Handle metafactory = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;"
                        + "Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
        Handle impl = new Handle(Opcodes.H_NEWINVOKESPECIAL, "mod/ModRecipe", "<init>", ctor, false);
        String instantiated = OLD.substring(0, OLD.indexOf(')') + 1) + "Lmod/ModRecipe;";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "factory", "()L" + BAKER + ";", null, null);
        m.instructions.add(new InvokeDynamicInsnNode("create", "()L" + BAKER + ";", metafactory,
                Type.getMethodType(OLD), impl, Type.getMethodType(instantiated)));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 1;
        node.methods.add(m);

        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        for (String source : new String[] {"1.16.5", "1.19.2"}) assertNotNull(Mc1201Tables.loadChain(ForwardStage.chainFrom(source)).lambdas.get(BAKER + ".create" + OLD), source);
        Mc1201Migration.apply(node, h, Mc1201Tables.loadChain(ForwardStage.chainFrom("1.16.5")));

        InvokeDynamicInsnNode indy = (InvokeDynamicInsnNode) Arrays.stream(m.instructions.toArray())
                .filter(i -> i instanceof InvokeDynamicInsnNode).findFirst().orElseThrow();
        assertEquals(NEW, ((Type) indy.bsmArgs[0]).getDescriptor(), "the lambda now implements the method with the category");
        Handle adapter = (Handle) indy.bsmArgs[1];
        assertEquals("mod/Recipes", adapter.getOwner(), "a generated adapter in the mod class");
        MethodNode a = node.methods.stream().filter(x -> x.name.equals(adapter.getName())).findFirst().orElse(null);
        assertNotNull(a, "the adapter method exists");
        assertTrue(a.desc.startsWith(NEW.substring(0, NEW.indexOf(')') + 1)), "the adapter takes the new parameters: " + a.desc);
        // the constructor gets parameters 0, 1, 3, 4, 5, 6: the category (2) is skipped
        int[] loads = Arrays.stream(a.instructions.toArray()).filter(i -> i instanceof VarInsnNode).mapToInt(i -> ((VarInsnNode) i).var).toArray();
        assertEquals("[0, 1, 3, 4, 5, 6]", Arrays.toString(loads));
        MethodInsnNode call = Arrays.stream(a.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i)
                .findFirst().orElseThrow();
        assertEquals("mod/ModRecipe", call.owner);
        assertEquals(ctor, call.desc, "the mod's constructor keeps its six parameters");
    }
}
