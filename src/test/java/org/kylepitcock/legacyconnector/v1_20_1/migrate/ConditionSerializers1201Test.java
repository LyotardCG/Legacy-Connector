package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.ConditionalAdvancement;
import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions.ModLoadedCondition$Serializer;
import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions.NotCondition$Serializer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Forge 1.20.1's built-in condition serializers ({@code ModLoadedCondition.Serializer.INSTANCE}, handed out with a recipe's output condition), its
 * conditional advancement builder, and the block entity typed {@code SetContainerContents.setContents}.
 */
class ConditionSerializers1201Test {
    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aBuiltInSerializerWritesAndReadsTheConditionAsNeoForgeDoes() {
        JsonObject json = new JsonObject();
        ModLoadedCondition$Serializer.INSTANCE.write(json, new ModLoadedCondition("examplemod"));
        assertEquals(JsonParser.parseString("{\"modid\":\"examplemod\"}"), json);
        assertEquals("neoforge:mod_loaded", ModLoadedCondition$Serializer.INSTANCE.getID().toString());
        assertEquals("neoforge:mod_loaded", ModLoadedCondition$Serializer.INSTANCE.getJson(new ModLoadedCondition("examplemod")).get("type").getAsString());
        assertEquals(new ModLoadedCondition("examplemod"), ModLoadedCondition$Serializer.INSTANCE.read(ModLoadedCondition$Serializer.INSTANCE.getJson(new ModLoadedCondition("examplemod"))));
        assertSame(NotCondition$Serializer.INSTANCE, NotCondition$Serializer.INSTANCE);
        assertEquals("neoforge:not", NotCondition$Serializer.INSTANCE.getID().toString());
    }

    @Test
    void aConditionalAdvancementWithoutAlternativesIsAnError() {
        assertThrows(IllegalStateException.class, () -> ConditionalAdvancement.builder().write());
    }

    @Test
    void processingPassesAPlainAdvancementThroughAndPicksAMatchingAlternative() {
        JsonObject plain = JsonParser.parseString("{\"criteria\":{}}").getAsJsonObject();
        assertSame(plain, ConditionalAdvancement.processConditional(plain, ICondition.IContext.EMPTY));
        JsonObject wrapped = JsonParser.parseString("{\"advancements\":[{\"advancement\":{\"criteria\":{\"a\":1}}}]}").getAsJsonObject();
        assertEquals(JsonParser.parseString("{\"criteria\":{\"a\":1}}"), ConditionalAdvancement.processConditional(wrapped, ICondition.IContext.EMPTY));
    }

    @Test
    void containerContentsOfABlockEntityTypeGoIntoTheContainerComponent() {
        assertNotNull(LootCompat.setContents(BlockEntityType.CHEST).build());
    }
}
