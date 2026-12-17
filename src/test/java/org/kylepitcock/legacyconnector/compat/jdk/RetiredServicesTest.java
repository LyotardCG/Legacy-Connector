package org.kylepitcock.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonParser;
import java.net.URI;
import org.junit.jupiter.api.Test;

class RetiredServicesTest {
    @Test
    void todaysPricesTakeTheOldFormat() {
        var list = RetiredServices.commodities(JsonParser.parseString("""
                [{"commodityName":"metaalloys","minBuyPrice":246598,"maxBuyPrice":246598,"avgBuyPrice":246598,"minSellPrice":175417,"maxSellPrice":246586,"avgSellPrice":196316},
                 {"commodityName":"unknownartifact","minBuyPrice":null,"maxBuyPrice":null,"avgBuyPrice":null,"minSellPrice":303200,"maxSellPrice":306617,"avgSellPrice":304481},
                 {"commodityName":"unknownartifact3","avgBuyPrice":null,"avgSellPrice":null}]"""));
        assertEquals(2, list.size());
        var alloys = list.get(0).getAsJsonObject();
        assertEquals("Meta-Alloys", alloys.get("name").getAsString());
        assertEquals(196316, alloys.get("average_price").getAsInt());
        assertEquals(246586, alloys.get("max_sell_price").getAsInt());
        var sensor = list.get(1).getAsJsonObject();
        assertEquals("Thargoid Sensor", sensor.get("name").getAsString());
        assertFalse(sensor.has("max_buy_price"));
    }

    @Test
    void onlyTheRetiredAddressIsAnswered() throws Exception {
        assertNotNull(RetiredServices.open(URI.create("https://eddb.io/archive/v6/commodities.json").toURL()));
        assertNull(RetiredServices.open(URI.create("https://eddb.io/other").toURL()));
        assertNull(RetiredServices.open(URI.create("https://example.org/archive/v6/commodities.json").toURL()));
    }
}
