package org.kylebeep.legacyconnector.compat.mods.thaumcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;

class Tc4ObjectTagsTest {
    private static List<Object> key(Object item, int meta) {
        return Arrays.asList(item, meta);
    }

    private static Map<Object, Object> table(Object... pairs) {
        Map<Object, Object> t = new ConcurrentHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) t.put(pairs[i], pairs[i + 1]);
        return t;
    }

    @Test
    void entriesWithoutAnItemAreRemoved() {
        Map<Object, Object> t = table(key(null, 0), "blood", key("stone", 0), "terra", key("stone", 1), "terra 2");
        assertEquals(1, Tc4ObjectTags.dropItemless(t));
        assertEquals(table(key("stone", 0), "terra", key("stone", 1), "terra 2"), t);
        assertEquals(0, Tc4ObjectTags.dropItemless(t));
    }

    @Test
    void emptyAnswersOfModernItemsAreForgotten() {
        Map<Object, Object> t = table(key("modern a", 0), "", key("modern b", 0), "metallum", key("stone", 0), "");
        Tc4ObjectTags.dropEmpty(t, i -> i.toString().startsWith("modern"), ""::equals);
        assertEquals(table(key("modern b", 0), "metallum", key("stone", 0), ""), t);
    }

    @Test
    void aSecondRegistrationOnlyAddsModernItems() throws Exception {
        Map<Object, Object> t = table(key("stone", 0), "changed by an add-on", key("modern a", 0), "from an add-on");
        Map<Object, Object> grouped = table();
        int added = Tc4ObjectTags.addFor(List.of(t, grouped), i -> i.toString().startsWith("modern"), v -> v, () -> {
            t.put(key("stone", 0), "terra 2");
            t.put(key("dirt", 0), "removed by an add-on");
            t.put(key("modern a", 0), "own");
            t.put(key("modern copper", 0), "metallum 3");
            grouped.put(key("anvil", 0), "group");
        });
        assertEquals(1, added);
        assertEquals(table(key("stone", 0), "changed by an add-on", key("modern a", 0), "from an add-on", key("modern copper", 0), "metallum 3"), t);
        assertEquals(table(), grouped);
    }

    @Test
    void aValueChangedInPlaceIsAsBefore() throws Exception {
        List<String> addon = new java.util.ArrayList<>(List.of("ignis 4"));
        Map<Object, Object> t = table(key("bucket", 0), addon);
        Tc4ObjectTags.addFor(List.of(t), i -> i.toString().startsWith("modern"), v -> new java.util.ArrayList<>((List<?>) v), () -> {
            @SuppressWarnings("unchecked") List<String> live = (List<String>) t.get(key("bucket", 0));
            live.add("vacuos 0");
        });
        org.junit.jupiter.api.Assertions.assertSame(addon, t.get(key("bucket", 0)));
        assertEquals(List.of("ignis 4"), addon);
    }

    public static class Config {
        public static boolean foundCopperIngot;
        public static boolean foundTinIngot = true;
        public static boolean foundSilverIngot;
    }

    @Test
    void onlyMetalsThatExistNowAndWereNotFoundAreRaised() throws Exception {
        var raised = Tc4ObjectTags.metalsFound(Config.class, m -> !m.equals("Silver"));
        assertEquals(List.of("foundCopperIngot"), raised.stream().map(java.lang.reflect.Field::getName).toList());
        assertEquals(true, Config.foundCopperIngot);
        assertEquals(false, Config.foundSilverIngot);
    }

    @Test
    void aFailedRegistrationLeavesTheEntriesThatWereThere() {
        Map<Object, Object> t = table(key("stone", 0), "terra");
        assertThrows(NoSuchMethodException.class, () -> Tc4ObjectTags.addFor(List.of(t), i -> i.toString().startsWith("modern"), v -> v, () -> {
            t.clear();
            t.put(key("dirt", 0), "half");
            throw new NoSuchMethodException();
        }));
        assertEquals(table(key("stone", 0), "terra"), t);
    }
}
