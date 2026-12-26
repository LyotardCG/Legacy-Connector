package legacyconnector.v1_20_1;

import java.util.List;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** The arrays a 1.20.1 mod reads from a {@code LootPool} (and its entries and conditions) by reflection (lists in 1.21.1); apart from {@link Early1201} so that it names no game class. */
final class LootPoolArrays1201 {
    private LootPoolArrays1201() {}

    /**
     * The pool's list for mod code that adds to it (Forge 28 to 36 kept the entries and conditions of a pool in an {@code ArrayList}): 1.21.1 keeps the
     * unchangeable list its data was read into, so the pool gets a changeable copy the first time. The pool's combined condition is the mod's to renew.
     */
    static List<?> changeable(java.lang.reflect.Field field, Object pool, List<?> list) {
        if (list.getClass() == java.util.ArrayList.class) return list;
        List<Object> copy = new java.util.ArrayList<>(list);
        try {
            field.set(pool, copy);
            return copy;
        } catch (IllegalAccessException e) {
            return list;
        }
    }

    static Object toArray(String field, List<?> list, Object value) {
        return switch (field) {
            case "entries", "children" -> list.toArray(new LootPoolEntryContainer[0]);
            case "conditions", "terms" -> list.toArray(new LootItemCondition[0]);
            case "functions" -> list.toArray(new LootItemFunction[0]);
            default -> value;
        };
    }
}
