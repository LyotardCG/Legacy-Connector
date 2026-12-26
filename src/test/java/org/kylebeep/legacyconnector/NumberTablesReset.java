package org.kylebeep.legacyconnector;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * For every test class that touches the number tables of blocks and items or what they are read through ({@code @ExtendWith}): it starts with the state of a
 * game without a world, and leaves that behind. The classes of a run share a JVM in an order that changes. {@code NumberTablesResetTest} asks for it.
 */
public final class NumberTablesReset implements BeforeAllCallback, AfterAllCallback {
    private static final String BRIDGE = "org.kylebeep.legacyconnector.v1_7_10.bridge.", STAND_INS = "org.kylebeep.legacyconnector.compat.backport.BackportStandIns1710";
    private static final String[] PAIRS = {"blocks", "reads", "blockReads", "items", "legacyItems", "byDamage", "damageOf"};

    private final Map<Field, Object> before = new LinkedHashMap<>();

    @Override
    public void beforeAll(ExtensionContext context) throws Exception {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta(); // the ore dictionary makes stacks when it is first asked, here in reset()
        reset();
        // which of a mod's blocks and items stand for the game's: set once while a game's mods load, never taken back
        for (String name : PAIRS) keep(field(BRIDGE + "VanillaEquivalents", name), false);
        for (String name : new String[] {"BLOCKS", "ITEMS"}) keep(field(STAND_INS, name), true);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void afterAll(ExtensionContext context) throws Exception {
        for (var e : before.entrySet()) {
            if (e.getKey().getDeclaringClass().getName().equals(STAND_INS)) {
                var map = (Map<Object, Object>) e.getKey().get(null);
                map.clear();
                map.putAll((Map<Object, Object>) e.getValue());
            } else {
                e.getKey().set(null, e.getValue());
            }
        }
        org.kylebeep.legacyconnector.v1_7_10.bridge.ItemBridge.standInAdded();
        reset();
    }

    private void keep(Field field, boolean copy) throws ReflectiveOperationException {
        before.put(field, copy ? new HashMap<>((Map<?, ?>) field.get(null)) : field.get(null));
    }

    private static Field field(String owner, String name) throws ReflectiveOperationException {
        Field field = Class.forName(owner).getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void call(Class<?> owner, String name) throws ReflectiveOperationException {
        var method = owner.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(null);
    }

    /** No world and no server's numbers, no mod's version on the stack, and every state of the modern game with its number. */
    public static void reset() throws ReflectiveOperationException {
        call(org.kylebeep.legacyconnector.core.numbers.SavedNumbers.class, "resetForTest");
        new org.kylebeep.legacyconnector.v1_12_2.bridge.Numbers1122(e -> {}).use(null, false); // with the primers' states and the statistics
        for (String registry : new String[] {"BLOCKS", "ITEMS"}) {
            Object reg = org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122.class.getField(registry).get(null);
            var forget = reg.getClass().getDeclaredMethod("mcc$forgetEarlier");
            forget.setAccessible(true);
            forget.invoke(reg);
        }
        new org.kylebeep.legacyconnector.v1_7_10.bridge.Numbers1710(e -> {}).use(null, false); // with the remembered numbers and the ore dictionary's map
        Class<?> ids = legacyconnector.v1_6_4.net.minecraft.util.Ids.class;
        call(ids, "forgetForTest");
        for (String versions : new String[] {"LOADER_VERSION", "SOURCE_VERSION"}) ((Map<?, ?>) field(ids.getName(), versions).get(null)).clear();
        GameForTests.states();
    }
}
