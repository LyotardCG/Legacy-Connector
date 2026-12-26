package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A block's own contents, given to the loot builder in 1.14 to 1.19.2's shape (context and consumer), are asked for in 1.21.1's (the consumer alone). */
class LegacyDynamicDrop1192Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theContextIsMadeWhenTheDropIsAsked() {
        int[] asked = {0};
        LootContext[] seen = new LootContext[1];
        LootParams.DynamicDrop host = LegacyDynamicDrop1192.host((context, output) -> {
            seen[0] = context;
            output.accept(ItemStack.EMPTY);
        }, () -> {
            asked[0]++;
            return null;
        });
        assertEquals(0, asked[0]);
        List<ItemStack> out = new ArrayList<>();
        host.add(out::add);
        assertEquals(1, asked[0]);
        assertNull(seen[0]);
        assertEquals(1, out.size());
        assertSame(ItemStack.EMPTY, out.get(0));
    }
}
