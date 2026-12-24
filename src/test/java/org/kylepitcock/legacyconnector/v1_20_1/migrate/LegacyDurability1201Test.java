package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Unbreakable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LegacyDurability1201Test {
    @BeforeAll
    static void bootstrapMinecraft() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(
                java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void anItemThatAsksAgainInsideItsHookGetsTheComponentAnswerOnce() {
        ItemStack stack = new ItemStack(Items.STICK);
        List<Boolean> nested = new ArrayList<>();
        // the hook reads its stack's tag, whose view asks isDamageableItem again: the nested question must not reach the hook
        Boolean answer = LegacyDurability1201.ask(s -> {
            nested.add(LegacyDurability1201.ask(t -> { throw new AssertionError("asked the item twice"); }, s));
            return true;
        }, stack);
        assertEquals(Boolean.TRUE, answer);
        assertEquals(1, nested.size());
        assertNull(nested.get(0));
        // the guard is released: the next question reaches the hook again
        assertEquals(Boolean.FALSE, LegacyDurability1201.ask(s -> false, stack));
    }

    @Test
    void anUnbreakableStackIsNotDamageable() {
        ItemStack stack = new ItemStack(Items.STICK);
        stack.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        assertEquals(Boolean.FALSE, LegacyDurability1201.ask(s -> true, stack));
    }
}
