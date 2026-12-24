package org.kylepitcock.legacyconnector.v1_16_5;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

/**
 * Members of the layer's stand-ins that translated 1.16.5 mods name and the offline link check found missing once it judged layer classes (the
 * probe's layer index): the structure starts' {@code NoneFeatureConfiguration} piece generation, 1.16's narrator option, 1.16's result
 * constructors. Each is checked by its exact descriptor, as the mod's bytecode names it.
 */
class ProbedLayerMembers1165Test {
    private static final String START_ARGS = "net.minecraft.core.RegistryAccess,net.minecraft.world.level.chunk.ChunkGenerator,"
            + "net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager,int,int,net.minecraft.world.level.biome.Biome,"
            + "net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration";

    /** 1.16 declared the monument's and the stronghold's start with {@code NoneFeatureConfiguration}: a mod's subclass calls super with that form. */
    @Test
    void theMonumentAndStrongholdStartsTakeTheNoneConfigurationForm() throws Exception {
        for (String start : new String[] {"OceanMonumentFeature1171$OceanMonumentStart", "StrongholdFeature1171$StrongholdStart"}) {
            Class<?> c = Class.forName("org.kylepitcock.legacyconnector.v1_17_1.world.structure." + start, false, getClass().getClassLoader());
            Method m = c.getMethod("generatePieces", types(START_ARGS));
            assertEquals(void.class, m.getReturnType(), start);
            assertTrue(Modifier.isPublic(m.getModifiers()), start);
        }
    }

    /** 1.16's {@code AbstractOption.NARRATOR}: a cycle option, read as a static field. */
    @Test
    void theNarratorOptionIsACycleOption() throws Exception {
        Class<?> option = Class.forName("org.kylepitcock.legacyconnector.v1_16_5.client.Option1165", false, getClass().getClassLoader());
        var field = option.getField("NARRATOR");
        assertTrue(Modifier.isStatic(field.getModifiers()));
        assertEquals("org.kylepitcock.legacyconnector.v1_16_5.client.CycleOption1165", field.getType().getName());
    }

    /** 1.16.5's four result constructors, as mods' subclasses call them; the class is open to those subclasses. */
    @Test
    void the1165ResultConstructorsExistAndTheClassCanBeExtended() throws Exception {
        Class<?> c = Class.forName("org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyRecipeResult", false, getClass().getClassLoader());
        assertTrue(!Modifier.isFinal(c.getModifiers()));
        String rl = "net.minecraft.resources.ResourceLocation", adv = "net.minecraft.advancements.Advancement$Builder",
                ser = "net.minecraft.world.item.crafting.RecipeSerializer", ing = "net.minecraft.world.item.crafting.Ingredient",
                item = "net.minecraft.world.item.Item";
        for (String args : new String[] {
                rl + "," + ser + ",java.lang.String," + ing + "," + item + ",int," + adv + "," + rl,
                "net.minecraft.data.recipes.ShapedRecipeBuilder," + rl + "," + item + ",int,java.lang.String,java.util.List,java.util.Map," + adv + "," + rl,
                rl + "," + item + ",int,java.lang.String,java.util.List," + adv + "," + rl,
                rl + ",java.lang.String," + ing + "," + item + ",float,int," + adv + "," + rl + "," + ser}) {
            assertTrue(Modifier.isPublic(c.getConstructor(types(args)).getModifiers()), args);
        }
    }

    private Class<?>[] types(String list) throws ClassNotFoundException {
        String[] names = list.split(",");
        Class<?>[] out = new Class<?>[names.length];
        for (int i = 0; i < names.length; i++) {
            out[i] = switch (names[i]) {
                case "int" -> int.class;
                case "float" -> float.class;
                default -> Class.forName(names[i], false, getClass().getClassLoader());
            };
        }
        return out;
    }
}
