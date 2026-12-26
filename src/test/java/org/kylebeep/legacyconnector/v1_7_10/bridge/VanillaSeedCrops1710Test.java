package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraftforge.common.IPlantable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Serene Seasons reads the crop of every seed in its list and asks for the crop's name: carrot and potato had none. */
class VanillaSeedCrops1710Test {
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
    void everyVanillaSeedNamesItsCrop() {
        assertSame(Blocks.carrots, ((IPlantable) Items.carrot).getPlant(null, 0, 0, 0));
        assertSame(Blocks.potatoes, ((IPlantable) Items.potato).getPlant(null, 0, 0, 0));
        assertSame(Blocks.wheat, ((IPlantable) Items.wheat_seeds).getPlant(null, 0, 0, 0));
        assertSame(Blocks.nether_wart, ((IPlantable) Items.nether_wart).getPlant(null, 0, 0, 0));
        assertEquals("minecraft:potatoes", BlockBridge.nameOf(((IPlantable) Items.potato).getPlant(null, 0, 0, 0)));
    }
}
