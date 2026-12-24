package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.client.gui.Font;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;

/** Forge 43's tooltip hooks took the caller's own font before the item's tooltip font and the fallback: 1.21.1's hooks would prefer the item's. */
class Tooltips1192FontTest {
    @Test
    void theCallersOwnFontWins() {
        // no item needed: the caller's font decides before the item is asked
        Font own = new Font(id -> null, false);
        Font fallback = new Font(id -> null, false);
        assertSame(own, Tooltips1192.fontFor(null, own, fallback));
    }
}
