package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * An enchantment instance a 1.20.1 mod makes before any world exists (an IMC message naming its own enchantment and a level cap): 1.21.1's constructor
 * reads the enchantment's data, which only a world has, and the message failed. The instance carries the holder, the level and the legacy weight
 * without asking the holder for its value.
 */
class PreWorldEnchantmentInstance1201Test {
    @BeforeAll
    static void bootstrapMinecraft() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    @SuppressWarnings("unchecked")
    void anInstanceBeforeAWorldKeepsHolderLevelAndWeight() {
        AtomicInteger asked = new AtomicInteger();
        Holder<Enchantment> noWorld = (Holder<Enchantment>) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Holder.class}, (p, m, a) -> {
            if (m.getName().equals("value")) {
                asked.incrementAndGet();
                throw new IllegalStateException("no world is loaded");
            }
            if (m.getName().equals("hashCode")) return 7;
            if (m.getName().equals("equals")) return p == a[0];
            return null;
        });
        EnchantmentInstance instance = HolderCompat.preWorldInstance(noWorld, 3, 2);
        assertSame(noWorld, instance.enchantment);
        assertEquals(3, instance.level);
        assertEquals(2, instance.getWeight().asInt());
        assertEquals(0, asked.get(), "the data of the enchantment is not read");
    }
}
