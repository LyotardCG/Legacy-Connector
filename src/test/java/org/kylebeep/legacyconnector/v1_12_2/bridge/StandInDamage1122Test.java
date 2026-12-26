package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** An item 1.12.2 never had keeps its components in the legacy tag; its wear is the metadata legacy code changes. */
class StandInDamage1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static ItemStack worn() {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        tool.setDamageValue(17);
        tool.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(42));
        return tool;
    }

    @Test
    void theWearLegacyCodeSetsIsTheItems() {
        for (int damage : new int[] {24, 0}) {
            var legacy = Stacks1122.fromModern(worn()).copy();
            assertEquals(17, legacy.getItemDamage());
            legacy.setItemDamage(damage);
            ItemStack back = Stacks1122.toModern(legacy);
            assertEquals(damage, back.getDamageValue());
            assertEquals(worn().get(DataComponents.CUSTOM_MODEL_DATA), back.get(DataComponents.CUSTOM_MODEL_DATA));
        }
    }

    @Test
    void anUntouchedStackComesBackUnchanged() {
        assertEquals(true, ItemStack.isSameItemSameComponents(worn(), Stacks1122.toModern(Stacks1122.fromModern(worn()).copy())));
    }
}
