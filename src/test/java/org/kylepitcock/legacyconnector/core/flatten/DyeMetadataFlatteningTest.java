package org.kylepitcock.legacyconnector.core.flatten;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.12 dye metadata: 0 is the ink sac (black), 15 is bone meal (white); the ore dictionary's dye names follow that order (dyeBlack = dye:0). */
class DyeMetadataFlatteningTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void allSixteenDyeDamagesAreTheirColours() {
        var expected = new net.minecraft.world.item.Item[] {Items.INK_SAC, Items.RED_DYE, Items.GREEN_DYE, Items.COCOA_BEANS, Items.LAPIS_LAZULI,
                Items.PURPLE_DYE, Items.CYAN_DYE, Items.LIGHT_GRAY_DYE, Items.GRAY_DYE, Items.PINK_DYE, Items.LIME_DYE, Items.YELLOW_DYE,
                Items.LIGHT_BLUE_DYE, Items.MAGENTA_DYE, Items.ORANGE_DYE, Items.BONE_MEAL};
        for (int meta = 0; meta < 16; meta++) assertEquals(expected[meta], VanillaFlattening.item("minecraft:dye", meta), "dye:" + meta);
    }
}
