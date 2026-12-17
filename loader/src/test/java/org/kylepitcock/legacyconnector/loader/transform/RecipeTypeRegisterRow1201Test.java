package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code RecipeType.register("a:b")} took a full id until 1.20.1; 1.21.1 reads the name as a path under {@code minecraft:}. A translated jar's call goes
 * to {@code RecipeCompat.recipeTypeRegister}, which parses the id.
 */
class RecipeTypeRegisterRow1201Test implements Opcodes {
    private static final String OWNER = "net/minecraft/world/item/crafting/RecipeType";
    private static final String DESC = "(Ljava/lang/String;)Lnet/minecraft/world/item/crafting/RecipeType;";

    @Test
    void registerWithAFullIdGoesToTheHelper() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/ModRecipeTypes";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "empty", "()Lnet/minecraft/world/item/crafting/RecipeType;", null, null);
        m.instructions.add(new LdcInsnNode("a:b"));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, OWNER, "register", DESC, true));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        MethodInsnNode call = (MethodInsnNode) m.instructions.getLast().getPrevious();
        assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/RecipeCompat.recipeTypeRegister" + DESC, call.owner + "." + call.name + call.desc);
        assertEquals(INVOKESTATIC, call.getOpcode());
    }
}
