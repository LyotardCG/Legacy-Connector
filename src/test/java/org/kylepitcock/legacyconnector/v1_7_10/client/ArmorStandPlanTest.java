package org.kylepitcock.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_7_10.client.WorldScreenshotTest.StandSlot;

/** The armor stand shot's plan: which stand wears or holds which of a mod's items. */
class ArmorStandPlanTest {
    private static final Map<String, StandSlot> SLOTS = Map.ofEntries(
            Map.entry("a_helmet", StandSlot.HEAD), Map.entry("a_chest", StandSlot.CHEST), Map.entry("a_legs", StandSlot.LEGS), Map.entry("a_boots", StandSlot.FEET),
            Map.entry("b_helmet", StandSlot.HEAD), Map.entry("b_boots", StandSlot.FEET),
            Map.entry("sword", StandSlot.MAIN_HAND), Map.entry("pick", StandSlot.MAIN_HAND), Map.entry("bow", StandSlot.MAIN_HAND),
            Map.entry("shield", StandSlot.OFF_HAND), Map.entry("ingot", StandSlot.NONE));

    private static List<List<String>> plan(int max, String... items) {
        return WorldScreenshotTest.planStands(Arrays.asList(items), SLOTS::get, max);
    }

    @Test
    void armorSetsFillOneStandEachInOrder() {
        var stands = plan(6, "a_helmet", "a_chest", "a_legs", "a_boots", "b_helmet", "b_boots", "ingot");
        assertEquals(2, stands.size());
        assertEquals(Arrays.asList("a_helmet", "a_chest", "a_legs", "a_boots", null, null), stands.get(0));
        assertEquals(Arrays.asList("b_helmet", null, null, "b_boots", null, null), stands.get(1));
    }

    @Test
    void heldItemsGoOnePerStandBesideTheArmor() {
        var stands = plan(6, "a_helmet", "sword", "pick", "shield", "bow");
        assertEquals(3, stands.size());
        assertEquals(Arrays.asList("a_helmet", null, null, null, "sword", "shield"), stands.get(0));
        assertEquals("pick", stands.get(1).get(4));
        assertEquals("bow", stands.get(2).get(4));
    }

    @Test
    void capAndNothingToShow() {
        assertEquals(2, plan(2, "sword", "pick", "bow").size());
        assertTrue(plan(6, "ingot").isEmpty());
    }
}
