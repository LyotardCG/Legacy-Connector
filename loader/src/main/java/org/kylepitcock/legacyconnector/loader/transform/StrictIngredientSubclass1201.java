package org.kylepitcock.legacyconnector.loader.transform;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mod class that extended Forge 1.20.1's {@code StrictNBTIngredient} or {@code PartialNBTIngredient}: both map onto 1.21.1's {@code Ingredient} (their
 * {@code of} calls go to native ingredients), which has neither {@code Ingredient(ItemStack)} nor {@code Ingredient(Set, CompoundTag)}, so constructing the
 * subclass failed (a circuit ingredient used by recipe generation on every world creation; a library's NBT ingredient read by the first data load).
 * Such a class, recognised after the renames by its super constructor call, extends {@code LegacyStrictNBTIngredient} or {@code LegacyPartialNBTIngredient}
 * instead, whose constructor and behaviour are 1.20.1's; its super calls go there too.
 */
final class StrictIngredientSubclass1201 {
    private StrictIngredientSubclass1201() {}

    static final String INGREDIENT = "net/minecraft/world/item/crafting/Ingredient";
    static final String LEGACY = "legacyconnector/v1_20_1/net/minecraftforge/common/crafting/LegacyStrictNBTIngredient";
    static final String LEGACY_PARTIAL = "legacyconnector/v1_20_1/net/minecraftforge/common/crafting/LegacyPartialNBTIngredient";
    static final String STACK_CTOR = "(Lnet/minecraft/world/item/ItemStack;)V";
    static final String PARTIAL_CTOR = "(Ljava/util/Set;Lnet/minecraft/nbt/CompoundTag;)V";

    /** Returns the number of classes moved. */
    static int apply(List<ClassNode> nodes) {
        int moved = 0;
        for (ClassNode n : nodes) {
            if (!INGREDIENT.equals(n.superName)) continue;
            String parent = callsConstructor(n, STACK_CTOR) ? LEGACY : callsConstructor(n, PARTIAL_CTOR) ? LEGACY_PARTIAL : null;
            if (parent == null) continue;
            n.superName = parent;
            for (MethodNode m : n.methods) {
                if (m.instructions == null) continue;
                for (AbstractInsnNode in : m.instructions) {
                    if (in instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.owner.equals(INGREDIENT)) mi.owner = parent;
                }
            }
            moved++;
        }
        return moved;
    }

    private static boolean callsConstructor(ClassNode n, String desc) {
        for (MethodNode m : n.methods) {
            if (!m.name.equals("<init>") || m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.owner.equals(INGREDIENT) && mi.name.equals("<init>")
                        && mi.desc.equals(desc)) return true;
            }
        }
        return false;
    }
}
