package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class OldFieldOrder1201Test {
    @SuppressWarnings("unused")
    static class Today {
        static Object GSON;
        Object registries;
        Object byType;
        boolean hasErrors;
    }

    @SuppressWarnings("unused")
    static class Gone {
        Object recipes;
    }

    @Test
    void oldFieldsKeepTheirPlacesAndNewOnesFollow() throws Exception {
        Field recipes = Gone.class.getDeclaredField("recipes");
        Field[] out = OldFieldOrder1201.arrange(Today.class.getDeclaredFields(), new String[] {"GSON", "recipes", "hasErrors"}, n -> recipes);
        assertEquals(java.util.List.of("GSON", "recipes", "hasErrors", "registries", "byType"), Arrays.stream(out).map(Field::getName).toList());
    }

    @Test
    void theTableIsReadByClassAndVersion() {
        var orders = OldFieldOrder1201.parse("1.14.4,1.15.2\ta/B\tx y\n1.20.1\ta/B\tx z y\n");
        assertArrayEquals(new String[] {"x", "y"}, orders.get("a/B").get("1.15.2"));
        assertArrayEquals(new String[] {"x", "z", "y"}, orders.get("a/B").get("1.20.1"));
    }

    /** A mod reads the third field of the recipe manager, casts it to a map and looks for it by type, as 1.14.4 to 1.20.1 declared it. */
    @Test
    void theRecipeManagersThirdFieldIsItsRecipes() throws Exception {
        Field[] fields = OldFieldOrder1201.arrange(net.minecraft.world.item.crafting.RecipeManager.class.getDeclaredFields(),
                new String[] {"GSON", "LOGGER", "recipes", "hasErrors"}, n -> {
                    try {
                        return legacyconnector.v1_20_1.Early1201.classGetDeclaredField(net.minecraft.world.item.crafting.RecipeManager.class, n);
                    } catch (NoSuchFieldException e) {
                        throw new IllegalStateException(e);
                    }
                });
        fields[2].setAccessible(true);
        assertEquals(java.util.Map.class, legacyconnector.v1_20_1.Early1201.fieldGetType(fields[2]));
        assertEquals("recipes", legacyconnector.v1_20_1.Early1201.fieldGetName(fields[2]));
        assertEquals(java.lang.reflect.Modifier.PRIVATE, legacyconnector.v1_20_1.Early1201.fieldGetModifiers(fields[2]));
        var manager = new net.minecraft.world.item.crafting.RecipeManager(net.minecraft.core.HolderLookup.Provider.create(java.util.stream.Stream.empty()));
        assertEquals(java.util.Map.of(), legacyconnector.v1_20_1.Early1201.fieldGet(fields[2], manager));
        assertEquals("hasErrors", fields[3].getName());
    }
}
