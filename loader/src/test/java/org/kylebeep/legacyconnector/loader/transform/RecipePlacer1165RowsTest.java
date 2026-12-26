package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A 1.16 mod's own recipe placer: 1.21.1 calls it with the recipe's holder, and its inherited single item moves go to the layer's helpers. */
class RecipePlacer1165RowsTest implements Opcodes {
    private static final String PLACER = "net/minecraft/recipebook/ServerPlaceRecipe", RECIPE = "Lnet/minecraft/world/item/crafting/Recipe;";
    private static final String TO_GRID = "(Lnet/minecraft/world/inventory/Slot;Lnet/minecraft/world/item/ItemStack;)V";

    private static MethodNode calling(String name, String desc, int opcode, String owner, String called, String calledDesc) {
        MethodNode m = new MethodNode(ACC_PROTECTED, name, desc, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        int slot = 1;
        for (Type t : Type.getArgumentTypes(calledDesc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(ILOAD), slot));
            slot += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(opcode, owner, called, calledDesc, false));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = m.maxLocals = slot;
        return m;
    }

    private static List<String> calls(ClassNode n, String name, String desc) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : n.methods) if (m.name.equals(name) && m.desc.equals(desc)) for (AbstractInsnNode in : m.instructions)
            if (in instanceof MethodInsnNode c) out.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name + c.desc);
        return out;
    }

    private static ClassNode translated(String version) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "test/Placer";
        n.superName = PLACER;
        n.methods.add(calling("handleRecipeClicked", "(" + RECIPE + "Z)V", INVOKESPECIAL, PLACER, "handleRecipeClicked", "(" + RECIPE + "Z)V"));
        n.methods.add(calling("toGrid", TO_GRID, INVOKEVIRTUAL, "test/Placer", "moveItemToGrid", TO_GRID));
        n.methods.add(calling("toInventory", "(I)V", INVOKEVIRTUAL, "test/Placer", "moveItemToInventory", "(I)V"));
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource(version));
        return n;
    }

    @Test
    void thePlacerIsCalledWithTheHolder() {
        for (String version : new String[] {"1.16.5", "1.18.2", "1.20.1"}) {
            ClassNode n = translated(version);
            assertEquals(List.of("AbstractGaps1201.recipeValue(Lnet/minecraft/world/item/crafting/RecipeHolder;)" + RECIPE, "Placer.handleRecipeClicked(" + RECIPE + "Z)V"),
                    calls(n, "handleRecipeClicked", "(Lnet/minecraft/world/item/crafting/RecipeHolder;Z)V"), version);
            assertEquals(List.of("RecipePlacement1201.moveItemToGrid(L" + PLACER + ";" + TO_GRID.substring(1)), calls(n, "toGrid", TO_GRID), version);
        }
        assertEquals(List.of("RecipePlacement1165.moveItemToInventory(L" + PLACER + ";I)V"), calls(translated("1.16.5"), "toInventory", "(I)V"));
    }
}
