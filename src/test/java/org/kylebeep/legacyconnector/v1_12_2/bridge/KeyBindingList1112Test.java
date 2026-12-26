package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.settings.KeyBinding;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@code KeyBinding.KEYBIND_ARRAY} as the list it was up to 1.11.2. */
class KeyBindingList1112Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void aBindingIsTakenOutAndPutBack() {
        List<KeyBinding> list = KeyBinding.mcc$keybindList1112;
        KeyBinding a = new KeyBinding("listtest.a", 30, "listtest"), b = new KeyBinding("listtest.b", 31, "listtest");
        int size = list.size();
        assertTrue(list.contains(a) && list.contains(b));
        assertTrue(list.removeIf(k -> k == a));
        assertFalse(list.contains(a));
        assertTrue(list.contains(b));
        assertEquals(size - 1, list.size());
        list.add(a);
        assertTrue(list.contains(a));
        assertEquals(size, list.size());
    }
}
