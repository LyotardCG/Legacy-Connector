package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

/** A mixin into a block's 1.20.1 tooltip method (a BlockGetter where 1.21.1 passes the tooltip context) targets the 1.21.1 method. */
class BlockTooltip1201RowsTest {
    private static final String OLD = "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/BlockGetter;Ljava/util/List;Lnet/minecraft/world/item/TooltipFlag;)V";
    private static final String NEW = "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/Item$TooltipContext;Ljava/util/List;Lnet/minecraft/world/item/TooltipFlag;)V";

    @Test
    void blockTooltipTargetsTakeTheTooltipContext() {
        for (String block : new String[] {"Block", "ShulkerBoxBlock", "SpawnerBlock", "DecoratedPotBlock"}) {
            TargetRemap.Entry e = TargetRemap.method("net/minecraft/world/level/block/" + block, "appendHoverText", OLD);
            assertNotNull(e, block);
            assertEquals(NEW, e.newDesc(), block);
            assertEquals("0", e.argMap().get(0), block);
            assertEquals("MixinTargetCompat.blockGetterOf@1", e.argMap().get(1), block);
            assertEquals("2", e.argMap().get(2), block);
            assertEquals("3", e.argMap().get(3), block);
        }
    }
}
