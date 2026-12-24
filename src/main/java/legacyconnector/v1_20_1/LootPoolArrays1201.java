package legacyconnector.v1_20_1;

import java.util.List;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** The arrays a 1.20.1 mod reads from a {@code LootPool} (and its entries and conditions) by reflection (lists in 1.21.1); apart from {@link Early1201} so that it names no game class. */
final class LootPoolArrays1201 {
    private LootPoolArrays1201() {}

    static Object toArray(String field, List<?> list, Object value) {
        return switch (field) {
            case "entries", "children" -> list.toArray(new LootPoolEntryContainer[0]);
            case "conditions", "terms" -> list.toArray(new LootItemCondition[0]);
            case "functions" -> list.toArray(new LootItemFunction[0]);
            default -> value;
        };
    }
}
