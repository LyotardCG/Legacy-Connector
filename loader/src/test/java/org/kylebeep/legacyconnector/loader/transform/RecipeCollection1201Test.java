package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.ACC_ABSTRACT;
import static org.objectweb.asm.Opcodes.ACC_INTERFACE;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.V17;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * #728: the recipe book's {@code RecipeCollection} holds {@code RecipeHolder}s since 1.20.2 under the same erased descriptors. A mod's own recipe screen
 * read them as recipes and failed its cast in {@code init()}; its calls and its accessors of the sets go to {@code RecipeCollections1201}.
 */
class RecipeCollection1201Test {
    private static final String OWNER = "net/minecraft/client/gui/screens/recipebook/RecipeCollection";

    @Test
    void theCallsThatHandOutHoldersHaveRows() {
        for (String key : List.of("getRecipes()Ljava/util/List;", "getRecipes(Z)Ljava/util/List;", "getDisplayRecipes(Z)Ljava/util/List;",
                "isCraftable(Lnet/minecraft/world/item/crafting/Recipe;)Z", "<init>(Lnet/minecraft/core/RegistryAccess;Ljava/util/List;)V",
                "$get$recipes()Ljava/util/List;", "$get$craftable()Ljava/util/Set;", "$get$fitsDimensions()Ljava/util/Set;", "$get$known()Ljava/util/Set;")) {
            var row = Mc1201Tables.get().calls.get(OWNER + "." + key);
            assertNotNull(row, key);
            assertTrue(row.helper().endsWith("/RecipeCollections1201"), key + " -> " + row.helper());
        }
    }

    @Test
    void accessorsOfTheSetsGoToTheRecipeViews() {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        c.name = "test/CollectionAccessor";
        c.superName = "java/lang/Object";
        for (String field : List.of("craftable", "fitsDimensions")) {
            MethodNode m = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "mod$" + field, "()Ljava/util/Set;", null, null);
            AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
            a.values = new ArrayList<>(List.of("value", field));
            m.visibleAnnotations = new ArrayList<>(List.of(a));
            c.methods.add(m);
        }
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertEquals(2, Mixin1201.standInRetypedAccessors(c, OWNER, new Mc1201Hierarchy(), Mc1201Tables.get(), st));
        assertTrue(c.methods.isEmpty());
        assertEquals("craftable", st.retypedAccessors.get("test/CollectionAccessor.mod$craftable()Ljava/util/Set;").name());
        assertEquals("fitsDimensions", st.retypedAccessors.get("test/CollectionAccessor.mod$fitsDimensions()Ljava/util/Set;").name());
    }
}
