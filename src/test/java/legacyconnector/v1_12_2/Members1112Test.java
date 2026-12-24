package legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.mezz.jei.api.gui.ICraftingGridHelper;
import legacyconnector.v1_12_2.mezz.jei.api.gui.IGuiItemStackGroup;
import legacyconnector.v1_12_2.net.minecraft.stats.StatBase;
import legacyconnector.v1_12_2.net.minecraft.util.JsonSerializableSet;
import org.junit.jupiter.api.Test;

/** 1.11.2 members the 1.12.2 shim keeps for 1.11.2 jars (the probe found them stubbed). */
class Members1112Test {
    @Test
    void jsonSerializableSetSavesAsAnArray() {
        JsonSerializableSet set = new JsonSerializableSet();
        set.add("Plains");
        set.add("Lush Desert");
        var json = set.getSerializableElement();
        assertTrue(json.isJsonArray());
        JsonSerializableSet back = new JsonSerializableSet();
        back.fromJson(com.google.gson.JsonParser.parseString(json.toString()));
        assertEquals(set, back);
    }

    @Test
    void statKeepsItsProgressClass() {
        assertSame(JsonSerializableSet.class, statOf("stat.test").setSerializableClazz(JsonSerializableSet.class).getSerializableClazz());
    }

    @Test
    void jei4GridOutputGoesToTheHelpersOutputSlot() {
        List<Integer> slots = new ArrayList<>();
        IGuiItemStackGroup group = (IGuiItemStackGroup) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {IGuiItemStackGroup.class}, (proxy, method, args) -> {
                    if (method.getName().equals("set")) slots.add((Integer) args[0]);
                    return null;
                });
        ICraftingGridHelper helper = new ICraftingGridHelper() {
            @Override
            public void setInputs(IGuiItemStackGroup g, List<List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack>> input) {
            }

            @Override
            public void setInputs(IGuiItemStackGroup g, List<List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack>> input, int w, int h) {
            }

            @Override
            public int mcc$outputSlot() {
                return 9;
            }
        };
        helper.setOutput(group, List.of());
        assertEquals(List.of(9), slots);
    }

    private static StatBase statOf(String id) {
        return new StatBase(id, null);
    }
}
