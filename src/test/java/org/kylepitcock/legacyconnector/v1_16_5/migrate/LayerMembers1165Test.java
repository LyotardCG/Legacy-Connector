package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.LegacyKeybindComponent1182;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.LegacyTranslatableComponent1182;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyThornsEnchantment;

/** 1.16 members of the layer's stand-in classes (thorns with a java.util.Random, world type names, component internals). */
class LayerMembers1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void thornsWithJavaRandom() {
        assertEquals(5, LegacyThornsEnchantment.getDamage(15, new Random(1)));
        int damage = LegacyThornsEnchantment.getDamage(3, new Random(1));
        assertTrue(damage >= 1 && damage <= 4);
        assertEquals(false, LegacyThornsEnchantment.shouldHit(0, new Random(1)));
    }

    @Test
    void worldTypeDisplayName() {
        ForgeWorldType1165 type = new ForgeWorldType1165(null);
        assertEquals(type.getTranslationKey(), ((net.minecraft.network.chat.contents.TranslatableContents) type.getDisplayName().getContents()).getKey());
    }

    @Test
    void componentInternals() {
        LegacyTranslatableComponent1182 component = new LegacyTranslatableComponent1182("chat.type.text", "a", "b");
        assertTrue(component.decomposedParts.isEmpty(), "empty before decompose(), as in 1.16");
        component.decompose();
        // "<%s> %s" in the built-in English: the literal pieces and the arguments
        assertEquals(List.of("<", "a", "> ", "b"), component.decomposedParts.stream().map(FormattedText::getString).toList());
        assertEquals("key.jump", new LegacyKeybindComponent1182("key.jump").getNestedComponent().getString());
    }
}
