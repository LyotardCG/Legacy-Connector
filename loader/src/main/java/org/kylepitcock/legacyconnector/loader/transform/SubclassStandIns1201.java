package org.kylepitcock.legacyconnector.loader.transform;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stand-ins that only a jar extending the class gets: 1.21.1 made a 1.20.1 class final (a record) that a mod subclasses together with its owner (a
 * mod's replacement of a vanilla advancement trigger with its own condition class). Such a jar names the layer's stand-ins for the whole group, everywhere
 * in the jar; every other jar keeps the vanilla classes. The runtime side links the two (for the enchanted-item trigger:
 * {@code MiscCompat.keepLegacyEnchantedItemTrigger} and the layer's {@code Criterion} mixin).
 */
final class SubclassStandIns1201 {
    private static final String MIG = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";

    /** Groups: extending any class of a group renames every class of it. */
    private static final List<Map<String, String>> GROUPS = List.of(Map.of(
            "net/minecraft/advancements/critereon/EnchantedItemTrigger", MIG + "LegacyEnchantedItemTrigger",
            "net/minecraft/advancements/critereon/EnchantedItemTrigger$TriggerInstance", MIG + "LegacyEnchantedItemInstance"));

    private SubclassStandIns1201() {
    }

    /** The renames for a jar whose classes have these supertypes (class to super class and interfaces, in the jar's names). */
    static Map<String, String> forJar(Map<String, String[]> supers) {
        Map<String, String> out = new HashMap<>();
        for (Map<String, String> group : GROUPS) {
            boolean extended = false;
            for (String[] s : supers.values()) {
                if (s.length > 0 && group.containsKey(s[0])) {
                    extended = true;
                    break;
                }
            }
            if (extended) out.putAll(group);
        }
        return out.isEmpty() ? Map.of() : out;
    }
}
