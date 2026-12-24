package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbilities;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testentries.ShearingTool1165;

/**
 * Forge 36 tool types answer NeoForge's dig abilities: 1.21.1's shears loot asks {@code shears_dig}, which a 1.16 item with the tool type "shears"
 * (a multi-tool's shearing mode) must answer, as 1.16 tables accepted it through that type.
 */
class ToolAbilities1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** An item outside registration: the item registry is open only for the constructor call, then is as it was. */
    private static <T extends Item> T item(java.util.function.Supplier<T> make) throws Exception {
        java.lang.reflect.Field frozen = net.minecraft.core.MappedRegistry.class.getDeclaredField("frozen");
        frozen.setAccessible(true);
        java.lang.reflect.Field intrusive = net.minecraft.core.MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
        intrusive.setAccessible(true);
        var items = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        boolean wasFrozen = frozen.getBoolean(items);
        Object before = intrusive.get(items);
        frozen.setBoolean(items, false);
        intrusive.set(items, new java.util.IdentityHashMap<>());
        try {
            return make.get();
        } finally {
            intrusive.set(items, before);
            frozen.setBoolean(items, wasFrozen);
        }
    }

    @Test
    void aLegacyItemsToolTypesAnswerDigAbilities() throws Exception {
        ShearingTool1165 tool = item(ShearingTool1165::new);
        ItemStack stack = new ItemStack(tool);
        assertTrue(Harvest1165.canPerformAction(tool, stack, ItemAbilities.SHEARS_DIG));
        assertTrue(Harvest1165.canPerformAction(tool, stack, ItemAbilities.PICKAXE_DIG));
        assertFalse(Harvest1165.canPerformAction(tool, stack, ItemAbilities.AXE_DIG));
        assertFalse(Harvest1165.canPerformAction(tool, stack, ItemAbilities.SHEARS_HARVEST), "only dig abilities: 1.16 harvested with the shears item");
        tool.shearing = false;
        assertFalse(Harvest1165.canPerformAction(tool, stack, ItemAbilities.SHEARS_DIG), "asked per stack, as getToolTypes(stack) was");
    }

    @Test
    void otherItemsKeepNeoForgesDefault() throws Exception {
        Item plain = item(() -> new Item(new Item.Properties()));
        assertFalse(Harvest1165.canPerformAction(plain, new ItemStack(plain), ItemAbilities.SHEARS_DIG));
        assertFalse(Harvest1165.canPerformAction(plain, new ItemStack(plain), ItemAbilities.PICKAXE_DIG));
    }
}
