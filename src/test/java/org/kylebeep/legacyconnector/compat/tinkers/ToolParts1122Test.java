package org.kylebeep.legacyconnector.compat.tinkers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** Which parts of a 1.7.10 bow or arrow are of a tool material, and as what the 1.12.2 material is asked for its traits. */
class ToolParts1122Test {
    static class ArrowAmmo {}

    static class ShortBow {}

    static class Crossbow {}

    static class Pickaxe {}

    /** A trait for projectiles: both interfaces have an {@code afterHit} with six parameters. */
    interface ITrait {
        String afterHit(int a, int b, int c, int d, int e, boolean f);
    }

    interface IProjectileTrait {
        String afterHit(int a, int b, int c, int d, int e, double f);
    }

    public static class Both implements IProjectileTrait, ITrait {
        @Override
        public String afterHit(int a, int b, int c, int d, int e, double f) {
            return "projectile";
        }

        @Override
        public String afterHit(int a, int b, int c, int d, int e, boolean f) {
            return "tool";
        }
    }

    @Test
    void shaftFletchingAndBowstringAreNoToolMaterials() {
        int id = 987654;
        ToolStandIns1122.material(id, new Object());
        CompoundTag infi = new CompoundTag();
        infi.putInt("Handle", id);
        assertFalse(ToolStandIns1122.carried(infi, new ArrowAmmo()));
        assertFalse(ToolStandIns1122.carried(infi, new ShortBow()));
        assertTrue(ToolStandIns1122.carried(infi, new Crossbow()));
        assertTrue(ToolStandIns1122.carried(infi, new Pickaxe()));
        infi.putInt("Head", id);
        assertTrue(ToolStandIns1122.carried(infi, new ArrowAmmo()));
    }

    @Test
    void aPartIsAskedForAsInThe1122Tool() {
        assertEquals(List.of("head", "projectile"), ToolStandIns1122.statTypes("Head", new ArrowAmmo()));
        assertEquals(List.of("bow", "head"), ToolStandIns1122.statTypes("Accessory", new ShortBow()));
        assertEquals(List.of("handle"), ToolStandIns1122.statTypes("Handle", new Pickaxe()));
    }

    @Test
    void aToolTraitsHitIsNotTheProjectiles() {
        assertEquals("tool", LegacyTraits1122.call(new Both(), "both", "afterHit", 6, 1, 2, 3, 4, 5, true));
    }
}
