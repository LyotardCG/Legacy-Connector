package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A slot's own {@code initialize(stack)} (1.19 to 1.19.2) and the lines of an old screen's {@code getTooltipFromItem}. */
class SlotInitialize1192Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static class Checked extends Slot {
        final List<String> calls;

        Checked(List<String> calls) {
            super(new SimpleContainer(2), 1, 0, 0);
            this.calls = calls;
        }

        @Override
        public void set(ItemStack stack) {
            calls.add("set");
        }

        @Override
        public void setChanged() {
            calls.add("changed");
        }
    }

    private static final class Own extends Checked implements SlotInitialize1192 {
        Own(List<String> calls) {
            super(calls);
        }

        @Override
        public void initialize(ItemStack stack) {
            calls.add("own");
            SlotInitialize1192.initializeDefault(this, stack);
        }
    }

    @Test
    void aSlotsOwnMethodIsAskedAndTheGamesBodyFillsTheContainer() {
        List<String> calls = new ArrayList<>();
        ItemStack stack = new ItemStack(net.minecraft.world.item.Items.STICK);
        Own own = new Own(calls);
        SlotInitialize1192.initialize(own, stack);
        assertEquals(List.of("own", "changed"), calls);
        assertEquals(stack, own.container.getItem(1));
        calls.clear();
        Checked plain = new Checked(calls);
        SlotInitialize1192.initialize(plain, stack);
        assertEquals(List.of("changed"), calls);
        assertEquals(stack, plain.container.getItem(1));
    }

    @Test
    void linesOfA1152ScreenBecomeComponents() {
        List<Component> lines = List.of(Component.literal("a"));
        assertEquals(lines, Gui1192.tooltipLines(lines));
        assertEquals(List.of(Component.literal("a"), Component.literal("b")), Gui1192.tooltipLines(List.of("a", "b")));
    }
}
