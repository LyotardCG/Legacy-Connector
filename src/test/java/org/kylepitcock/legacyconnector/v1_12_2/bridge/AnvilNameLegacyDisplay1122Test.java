package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A name given in an anvil is the legacy stack's display name (a ritual that wants a sword renamed read nothing, #695). */
class AnvilNameLegacyDisplay1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void customNameIsDisplayName() {
        ItemStack modern = new ItemStack(Items.DIAMOND_SWORD);
        modern.set(DataComponents.CUSTOM_NAME, Component.literal("Netherbane"));
        var legacy = Stacks1122.fromModern(modern);
        assertTrue(legacy.hasDisplayName());
        assertEquals("Netherbane", legacy.getDisplayName());
        assertEquals("Netherbane", Stacks1122.toModern(legacy).get(DataComponents.CUSTOM_NAME).getString());
        legacy.clearCustomName();
        assertFalse(legacy.hasDisplayName());
        assertNull(Stacks1122.toModern(legacy).get(DataComponents.CUSTOM_NAME));
    }

    @Test
    void unnamedStackHasNoDisplayName() {
        assertFalse(Stacks1122.fromModern(new ItemStack(Items.DIAMOND_SWORD)).hasDisplayName());
    }
}
