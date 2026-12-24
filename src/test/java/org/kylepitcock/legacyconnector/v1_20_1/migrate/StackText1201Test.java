package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.20.1's {@code ItemStack.toString()}: count and the item's registry path, the text mods key maps and dedupe by. */
class StackText1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aStackReadsAsCountAndItemPath() {
        assertEquals("3 iron_ingot", RoundCompat.stackName(new ItemStack(Items.IRON_INGOT, 3)));
        assertEquals("0 air", RoundCompat.stackName(ItemStack.EMPTY));
    }

    @Test
    void untypedCallsAndConcatenationGiveTheSameText() {
        Object stack = new ItemStack(Items.DIAMOND_PICKAXE);
        assertEquals("1 diamond_pickaxe", ObjectNames1201.objectName(stack));
        assertEquals("1 diamond_pickaxe", ObjectNames1201.stringOf(stack));
        assertEquals(true, ObjectNames1201.mayBeItem(ItemStack.class));
        assertEquals("x", ObjectNames1201.objectName("x"));
    }
}
