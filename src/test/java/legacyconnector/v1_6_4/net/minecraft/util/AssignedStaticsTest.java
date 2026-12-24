package legacyconnector.v1_6_4.net.minecraft.util;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/**
 * 1.4.7 to 1.6.4 mods replaced a vanilla block or item and assigned the static ({@code Block.ice = new ...}); the facade setters record
 * that, and the getters of that static return the mod's object from then on.
 */
class AssignedStaticsTest {
    static class Vanilla {}

    static class Replacement extends Vanilla {}

    @Test
    void anAssignedStaticIsReadBack() {
        Vanilla vanilla = new Vanilla();
        Vanilla other = new Vanilla();
        assertSame(vanilla, Ids.vanillaStatic(Vanilla.class, vanilla), "nothing assigned: the vanilla object");

        Replacement mine = new Replacement();
        Ids.assignStatic(vanilla, mine);
        assertSame(mine, Ids.vanillaStatic(Vanilla.class, vanilla));
        assertSame(other, Ids.vanillaStatic(Vanilla.class, other), "other statics are untouched");

        Ids.assignStatic(vanilla, null);
        assertNull(Ids.vanillaStatic(Vanilla.class, vanilla), "a static set to null reads null");

        Ids.assignStatic(vanilla, vanilla);
        assertSame(vanilla, Ids.vanillaStatic(Vanilla.class, vanilla), "assigning the vanilla object back restores it");
    }
}
