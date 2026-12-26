package legacyconnector.v1_6_4.facade.cpw.mods.fml.common.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_6_4.cpw.mods.fml.client.registry.KeyBindingRegistry;
import legacyconnector.v1_6_4.cpw.mods.fml.common.TickType;
import legacyconnector.v1_7_10.cpw.mods.fml.common.FMLModContainer;
import legacyconnector.v1_7_10.cpw.mods.fml.common.IFuelHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.common.LoadController;
import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameRegistry;
import legacyconnector.v1_7_10.net.minecraft.client.settings.KeyBinding;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.compat.jdk.ReflectionCompat;
import org.kylebeep.legacyconnector.v1_7_10.bridge.FuelBridge;

/** Private FML fields mods fetch by name: each has to exist and be the state the layer works with, not a spare copy. */
class ReflectedFmlFieldsTest {
    private static Field field(Class<?> owner, String name) throws Exception {
        Field f = ReflectionCompat.getDeclaredField(owner, name);
        f.setAccessible(true);
        return f;
    }

    public static final class Listener {
        final List<Object> heard = new ArrayList<>();

        @Subscribe
        public void on(StringBuilder event) {
            heard.add(event);
        }
    }

    private static final class Container extends FMLModContainer {
        Container(String id) {
            super(id, null, null);
            mcc$useBus(LoadController.mcc$channel(id));
        }
    }

    @Test
    void aListenerOnTheContainersBusHearsTheModsLifecycleEvents() throws Exception {
        Container container = new Container("reflectedbus");
        Listener listener = new Listener();
        ((EventBus) ReflectionCompat.get(field(FMLModContainer.class, "eventBus"), container)).register(listener);
        StringBuilder event = new StringBuilder("loadComplete");
        LoadController.mcc$postToChannel("reflectedbus", event);
        LoadController.mcc$postToChannel("anothermod", new StringBuilder());
        assertEquals(1, listener.heard.size());
        assertSame(event, listener.heard.get(0));
    }

    @Test
    void aFuelHandlerListPutIntoTheRegistryIsTheOneInUse() throws Exception {
        Field handlers = field(GameRegistry.class, "fuelHandlers");
        Object original = ReflectionCompat.get(handlers, null);
        try {
            List<IFuelHandler> own = new ArrayList<>();
            ReflectionCompat.set(handlers, null, own);
            assertSame(own, GameRegistry.mcc$fuelHandlers());
            IFuelHandler later = stack -> 0;
            FuelBridge.register(later);
            assertEquals(List.of(later), own);
        } finally {
            ReflectionCompat.set(handlers, null, original);
        }
    }

    @Test
    void theKeyBindingRegistryListsItsHandlers() throws Exception {
        KeyBindingRegistry.KeyHandler handler = new KeyBindingRegistry.KeyHandler(new KeyBinding[0]) {
            @Override public void keyDown(EnumSet<TickType> types, KeyBinding kb, boolean tickEnd, boolean isRepeat) {}
            @Override public void keyUp(EnumSet<TickType> types, KeyBinding kb, boolean tickEnd) {}
            @Override public EnumSet<TickType> ticks() { return EnumSet.noneOf(TickType.class); }
            @Override public String getLabel() { return "test"; }
        };
        KeyBindingRegistry.registerKeyBinding(handler);
        assertTrue(((Set<?>) ReflectionCompat.get(field(KeyBindingRegistry.class, "keyHandlers"), KeyBindingRegistry.instance())).contains(handler));
    }

    @Test
    void theModObjectTableHoldsEachNameOnceUnderItsMod() {
        Map<Integer, String> names = new LinkedHashMap<>();
        names.put(1, "stone");
        names.put(4096, "amod:gear");
        names.put(4097, "amod:gear");
        names.put(4098, "bmod:gear");
        names.put(4099, null);
        var table = GameData.mcc$table(names);
        assertEquals(3, table.size());
        assertEquals(1, table.get("minecraft", "stone"));
        assertEquals(4096, table.get("amod", "gear"));
        assertEquals(4098, table.get("bmod", "gear"));
        assertFalse(table.containsRow("gear"));
    }

    @Test
    void theOlderFieldsAreThere() throws Exception {
        for (String name : List.of("idMap", "modObjectTable")) field(legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameData.class, name);
        field(legacyconnector.v1_7_10.cpw.mods.fml.common.registry.VillagerRegistry.class, "newVillagerIds");
        field(legacyconnector.v1_7_10.net.minecraftforge.common.ForgeHooks.class, "toolEffectiveness");
        assertNotSame(LoadController.mcc$channel("a"), LoadController.mcc$channel("b"));
    }
}
