package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.BarAndFoodItems;

/** Which 1.12 items answer the durability bar themselves (#708) and which foods end their eating themselves (#184). */
class ItemBarAndFood1122Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static void assertBar(boolean legacy, Item item) {
        var cb = new ItemCallbacks1122(item);
        assertTrue(cb.durabilityBar == legacy && cb.durability == legacy && cb.durabilityColor == legacy, item.getClass().getSimpleName());
    }

    @Test void anItemWithItsOwnBarOrDamageIsAskedForAllOfIt() {
        assertBar(true, new BarAndFoodItems.OwnBar());
        assertBar(true, new BarAndFoodItems.DamageInTag());
    }

    @Test void aVanillaStyleItemKeepsTheModernBar() {
        assertBar(false, new Item());
        assertBar(false, new Item().setMaxDamage(100));
    }

    @Test void onlyAFoodsOwnEndReplacesTheModernEating() {
        assertFalse(new ItemCallbacks1122(new BarAndFoodItems.PlainFood()).useFinish);
        assertTrue(new ItemCallbacks1122(new BarAndFoodItems.FoodWithEnd()).useFinish);
    }

    /** A 1.8.9 food's override becomes the bridge of the 1.12 form; its super call of the 1.8 form must eat, not come back through that bridge. */
    @Test void theOlderSuperCallEatsOnce() {
        var food = new BarAndFoodItems.FoodOf189();
        var stack = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(food, 3);
        food.onItemUseFinish(stack, null, (legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase) null);
        org.junit.jupiter.api.Assertions.assertEquals(1, food.calls);
        org.junit.jupiter.api.Assertions.assertEquals(2, stack.getCount());
    }
}
