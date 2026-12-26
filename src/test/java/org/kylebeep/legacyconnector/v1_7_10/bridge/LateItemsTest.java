package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.crossversion.VersionBridges;
import org.kylebeep.legacyconnector.core.data.CompatComponents;

/**
 * Old names bound to another version's items: a subtype that version lists has a modern item of its own, one it takes without listing is its
 * first variant with that version's meta on the stack, and both read back as the old name and meta.
 */
class LateItemsTest {
    @BeforeAll
    static void boot() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void anUnlistedSubtypeCarriesTheHostedMeta() {
        var powder = ItemBridge.wrapLate("LateItemsTest:powder", 2);
        ItemBridge.bindLate(powder, 0, Items.ECHO_SHARD, -1);
        ItemBridge.bindLate(powder, 1, Items.PRISMARINE_SHARD, 27);
        ItemBridge.finishLate(powder);
        var listed = ItemBridge.toModern(powder, 3, 0);
        assertSame(Items.ECHO_SHARD, listed.getItem());
        assertNull(listed.get(CompatComponents.legacyMeta()));
        var carried = ItemBridge.toModern(powder, 3, 1);
        assertSame(Items.PRISMARINE_SHARD, carried.getItem());
        assertEquals(27, carried.get(CompatComponents.legacyMeta()), "the hosted version's meta, not the old one");
        assertSame(powder, ItemBridge.legacyItemOf(carried));
        assertEquals(1, ItemBridge.legacyDamage(powder, carried));
        // the same modern item without that meta is still itself
        assertSame(ItemBridge.legacyItemOf(new net.minecraft.world.item.ItemStack(Items.PRISMARINE_SHARD)),
                ItemBridge.legacyItemOf(ItemBridge.toModern(ItemBridge.legacyItemOf(new net.minecraft.world.item.ItemStack(Items.PRISMARINE_SHARD)), 1, 0)));
        // once the hosted version lists it, its own item is used
        ItemBridge.bindLate(powder, 1, Items.HEART_OF_THE_SEA, -1);
        assertSame(Items.HEART_OF_THE_SEA, ItemBridge.toModern(powder, 1, 1).getItem());
        assertNull(ItemBridge.toModern(powder, 1, 1).get(CompatComponents.legacyMeta()));
    }

    @Test
    void listedOptionsComeBeforeUnlistedOnes() {
        VersionBridges.registerItems("late-items-test", new VersionBridges.Items() {
            @Override
            public net.minecraft.world.item.Item item(String namespace, String path, int meta) {
                return path.equals("listed") ? Items.STICK : null;
            }

            @Override
            public net.minecraft.world.item.Item carrier(String namespace, String path, int meta) {
                return path.equals("material") ? Items.BONE : null;
            }
        });
        var bridge = new VersionBridges.Bridge("1.7.10", "Old", "Old", "1", "late-items-test", "new", Map.of(), Map.of());
        assertEquals(new VersionBridges.Bound(Items.STICK, -1), VersionBridges.bound(bridge, "material:27|listed:0"));
        assertEquals(new VersionBridges.Bound(Items.BONE, 27), VersionBridges.bound(bridge, "gone:1|material:27"));
        assertNull(VersionBridges.bound(bridge, "gone:1"));
        assertEquals("new:material:27", VersionBridges.targetName(bridge, "gone:1|material:27"));
        assertEquals("new:listed:0", VersionBridges.targetName(bridge, "material:27|listed:0"));
    }
}
