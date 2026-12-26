package legacyconnector.v1_7_10.net.minecraft.entity.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The item entity in 1.7.10's ItemPickupEvent has been emptied, but its stack still tells what it was. */
class PickedUpItem1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void theStackKeepsItsItem() {
        ItemStack original = new ItemStack(Items.DIAMOND, 7);
        var item = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$emptied(original);
        assertEquals(0, item.mcc$count());
        assertSame(legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(original).getItem(), item.getItem());
        assertEquals(7, original.getCount());
    }
}
