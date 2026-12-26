package org.kylebeep.legacyconnector.v1_17_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_20_1.net.minecraftforge.event.TickEvent;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.LogicalSide;
import org.junit.jupiter.api.Test;

/** #659: a 1.16.5 mod that also ticks its data from the client tick ran it twice, because the client level's tick reached it too. */
class WorldTick1171Test {
    @Test
    void onlyNewerModsHearTheClientLevel() {
        IEventBus bus = BusBuilder.builder().build();
        List<String> heard = new ArrayList<>();
        bus.addListener(WorldTick1171.class, e -> heard.add("1.16.5 " + e.side + " " + e.phase));
        bus.addListener(TickEvent.LevelTickEvent.class, e -> heard.add("1.20.1 " + e.side + " " + e.phase));

        bus.post(WorldTick1171.of(LogicalSide.CLIENT, TickEvent.Phase.START, null, () -> true));
        assertEquals(List.of("1.20.1 CLIENT START"), heard);

        heard.clear();
        bus.post(WorldTick1171.of(LogicalSide.SERVER, TickEvent.Phase.END, null, () -> true));
        heard.sort(null);
        assertEquals(List.of("1.16.5 SERVER END", "1.20.1 SERVER END"), heard);
    }
}
