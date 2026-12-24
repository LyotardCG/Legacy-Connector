package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mixin into SmithingMenu that reads the selected recipe when the result is taken (a recipe that consumes its inputs its own way): 1.21.1 keeps a
 * RecipeHolder there, so the shadow of the old recipe type reads through a helper instead of dropping the injector.
 */
class SmithingMenuShadowTest {
    private static final String MENU = "net/minecraft/world/inventory/SmithingMenu";

    private static List<String> reroute(String source, String type) {
        ClassNode node = new ClassNode();
        node.name = "mod/SmithingMenuMixin";
        FieldNode shadow = new FieldNode(Opcodes.ACC_PRIVATE, "selectedRecipe", type, null, null);
        node.fields.add(shadow);
        MethodNode m = new MethodNode(Opcodes.ACC_PROTECTED, "onTake", "()V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, "selectedRecipe", type));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(m);
        assertTrue(Mixin1201.rerouteShadowedField(node, shadow, MENU, Mc1201Tables.forSource(source)), source);
        List<String> calls = new ArrayList<>();
        for (var in : m.instructions) {
            if (in instanceof MethodInsnNode mi) calls.add(mi.owner.substring(mi.owner.lastIndexOf('/') + 1) + "." + mi.name + mi.desc);
            assertTrue(!(in instanceof FieldInsnNode), "no access to the shadow is left: " + source);
        }
        return calls;
    }

    @Test
    void theSelectedRecipeIsTheHoldersRecipe() {
        String transform = "Lnet/minecraft/world/item/crafting/SmithingTransformRecipe;";
        assertEquals(List.of("SmithingMenu1192.selectedRecipe(L" + MENU + ";)" + transform), reroute("1.19.2", transform));
        String smithing = "Lnet/minecraft/world/item/crafting/SmithingRecipe;";
        assertEquals(List.of("MenuFields1201.selectedRecipe(L" + MENU + ";)" + smithing), reroute("1.20.1", smithing));
    }
}
