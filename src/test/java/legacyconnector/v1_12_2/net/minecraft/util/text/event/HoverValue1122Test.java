package legacyconnector.v1_12_2.net.minecraft.util.text.event;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class HoverValue1122Test {
    @BeforeAll static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    /** An enchantment is data: only the world's registries know it. */
    @Test void anEnchantedItemKeepsItsHoverText() {
        var event = JsonParser.parseString("{\"action\":\"show_item\",\"contents\":{\"id\":\"minecraft:iron_sword\",\"count\":1,"
                + "\"components\":{\"minecraft:enchantments\":{\"levels\":{\"minecraft:sharpness\":2}}}}}").getAsJsonObject();
        var value = HoverEvent.mcc$value(HoverEvent.Action.SHOW_ITEM, event, net.minecraft.data.registries.VanillaRegistries.createLookup());
        assertNotNull(value);
        assertTrue(value.getUnformattedText().contains("minecraft:iron_sword"), value.getUnformattedText());
    }
}
