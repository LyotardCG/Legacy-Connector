package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@link LootRegistryRefs}: a loot function's filter that names an entry nobody registered is left out, every other one stays. */
class LootRegistryRefsTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        LootRegistryRefs.add("testmod:random_item", "item_filter", "name", "minecraft:item");
        LootRegistryRefs.add("testmod:no_registry", "item_filter", "name", "testmod:absent");
    }

    private static String pruned(String function, String filter) {
        JsonElement table = JsonParser.parseString("{\"pools\":[{\"entries\":[{\"functions\":[{\"function\":\"" + function + "\",\"quality\":1" + filter + "}]}]}]}");
        LootRegistryRefs.prune(table);
        return table.getAsJsonObject().getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject().getAsJsonArray("functions").get(0).toString();
    }

    @Test
    void aFilterOnAnEntryNobodyRegisteredIsLeftOut() {
        assertEquals("{\"function\":\"testmod:random_item\",\"quality\":1}", pruned("testmod:random_item", ",\"item_filter\":{\"name\":\"othermod:gem\",\"force\":true}"));
    }

    @Test
    void otherFiltersStay() {
        String known = ",\"item_filter\":{\"name\":\"minecraft:stone\"}";
        assertEquals("{\"function\":\"testmod:random_item\",\"quality\":1" + known + "}", pruned("testmod:random_item", known));
        String list = ",\"item_filter\":{\"names\":[\"othermod:gem\"]}";
        assertEquals("{\"function\":\"testmod:random_item\",\"quality\":1" + list + "}", pruned("testmod:random_item", list));
        String gem = ",\"item_filter\":{\"name\":\"othermod:gem\"}";
        assertEquals("{\"function\":\"testmod:other\",\"quality\":1" + gem + "}", pruned("testmod:other", gem));
        assertEquals("{\"function\":\"testmod:no_registry\",\"quality\":1" + gem + "}", pruned("testmod:no_registry", gem));
    }
}
