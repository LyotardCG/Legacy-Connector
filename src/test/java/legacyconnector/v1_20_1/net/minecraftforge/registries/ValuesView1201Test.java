package legacyconnector.v1_20_1.net.minecraftforge.registries;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Forge 47's {@code getValues()} is a read-only view of its registry map. Mods call it once per creative tab build to find their own items; a
 * fresh copy of the whole item registry per call froze a large pack for seconds while its tabs were built.
 */
class ValuesView1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void valuesAreTheRegistryInIdOrderWithoutACopy() {
        Collection<Item> values = ForgeRegistries.ITEMS.getValues();
        assertEquals(BuiltInRegistries.ITEM.size(), values.size());
        List<Item> seen = new ArrayList<>(values);
        List<Item> expected = new ArrayList<>();
        BuiltInRegistries.ITEM.forEach(expected::add);
        assertEquals(expected, seen);
        assertSame(Items.AIR, seen.get(0));
    }

    @Test
    void containsAnswersByRegistryMembership() {
        Collection<Item> values = ForgeRegistries.ITEMS.getValues();
        assertTrue(values.contains(Items.DIAMOND));
        assertFalse(((Collection<?>) values).contains("minecraft:diamond"), "not an item at all");
        assertFalse(values.contains(Blocks.STONE), "an entry of another registry");
        assertFalse(values.contains(null));
    }

    @Test
    void valuesAreReadOnly() {
        Collection<Item> values = ForgeRegistries.ITEMS.getValues();
        assertThrows(UnsupportedOperationException.class, () -> values.add(Items.DIAMOND));
        assertThrows(UnsupportedOperationException.class, () -> values.remove(Items.DIAMOND));
        assertThrows(UnsupportedOperationException.class, values::clear);
    }
}
