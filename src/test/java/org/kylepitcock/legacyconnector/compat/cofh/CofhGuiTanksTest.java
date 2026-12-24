package org.kylepitcock.legacyconnector.compat.cofh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cofh.lib.gui.GuiBase;
import cofh.lib.gui.element.ElementFluidTank;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The reflection that finds the fluid gauges of a CoFH GUI (the JEI lookup of #293), without a client. */
class CofhGuiTanksTest {
    /** A tank class that is not public, like a mod's inner tank. */
    private static final class PrivateTank {
        public Object getFluid() {
            return "lava";
        }
    }

    private static final class EmptyTank {
        public Object getFluid() {
            return null;
        }
    }

    private static final class FakeGui extends GuiBase {
        FakeGui(Object... tanks) {
            int x = 10;
            for (Object t : tanks) {
                elements.add(new ElementFluidTank(x, 8, t));
                x += 20;
            }
        }
    }

    @Test
    void findsGaugeWithNonPublicTankAndSkipsEmptyOnes() {
        List<CofhGuiTanks.RawGauge> gauges = CofhGuiTanks.rawGauges(new FakeGui(new EmptyTank(), new PrivateTank()));
        assertEquals(1, gauges.size());
        var g = gauges.get(0);
        assertEquals(30, g.x());
        assertEquals(8, g.y());
        assertEquals(16, g.width());
        assertEquals(60, g.height());
        assertEquals("lava", g.legacyFluid());
    }

    @Test
    void anObjectThatIsNoCofhGuiHasNoGauges() {
        assertTrue(CofhGuiTanks.rawGauges(new Object()).isEmpty());
        assertTrue(CofhGuiTanks.rawGauges(null).isEmpty());
    }
}
