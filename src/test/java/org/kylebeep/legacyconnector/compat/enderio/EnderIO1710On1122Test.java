package org.kylebeep.legacyconnector.compat.enderio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.7.10 slice'n'splice IMC XML as 1.12.2 recipe XML (ore dictionary names only: no game needed), and the name tables. */
class EnderIO1710On1122Test {
    /** Every static field an old add-on may read answers a name the bridge has. */
    @Test
    void staticFieldsNameBridgedItemsAndBlocks() throws IOException {
        List<String> rows;
        try (var in = EnderIO1710On1122.class.getResourceAsStream("/legacyconnector/compat/enderio/cross-fills.tsv")) {
            rows = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
        int fields = 0;
        for (String row : rows) {
            String[] c = row.split("\t");
            if (!c[0].equals("static")) continue;
            var names = c[2].equals("block") ? EnderIO1710On1122.BRIDGE.blocks() : EnderIO1710On1122.BRIDGE.items();
            assertEquals("EnderIO", c[3]);
            for (String f : c[4].split(",")) {
                assertTrue(names.containsKey(f.substring(f.indexOf('=') + 1)), f);
                fields++;
            }
        }
        assertTrue(fields > 80, "both rows read: " + fields);
    }

    @Test
    void metasOfTheOldNamesThatHadSeveral() {
        var items = EnderIO1710On1122.BRIDGE.items();
        var blocks = EnderIO1710On1122.BRIDGE.blocks();
        // 1.7.10's subtype counts, from its own registry
        assertEquals(9, items.get("itemPowderIngot").length);
        assertEquals("item_material:39", items.get("itemPowderIngot")[6], "enderium base sits between ender pearl and obsidian powder");
        assertEquals(2, items.get("itemBasicFilterUpgrade").length);
        assertEquals(6, blocks.get("blockElectricLight").length);
        assertEquals(6, blocks.get("blockFusedQuartz").length);
        assertEquals("=enderio:cloud_seed_bucket", items.get("bucketCloud_seed")[0]);
        assertEquals("=enderio:block_fluid_cloud_seed", blocks.get("blockCloud_seed")[0]);
    }

    private static String stack(String ore, int slot) {
        return "<itemStack oreDictionary=\"" + ore + "\" slot=\"" + slot + "\"/>";
    }

    @Test
    void sliceAndSpliceRecipeKeepsItsSlotOrder() {
        String xml = "<SliceAndSpliceRecipes><recipeGroup name=\"Test\"><recipe name=\"Skull\" energyCost=\"20000\"><input>"
                + stack("ingotSoularium", 2) + stack("ingotIron", 0) + stack("skull", 1) + stack("itemSilicon", 3) + stack("dustRedstone", 4)
                + stack("itemSilicon", 5) + "</input><output><itemStack oreDictionary=\"skullZombie\" number=\"2\"/></output></recipe></recipeGroup>"
                + "</SliceAndSpliceRecipes>";
        String out = EnderIO1710On1122.fromXml("recipe:slicensplice", xml, "test");
        String body = out.substring(out.indexOf("<slicing"));
        assertEquals("<slicing energy=\"20000\">\n"
                + "      <input name=\"oredict:ingotIron\"/>\n"
                + "      <input name=\"oredict:skull\"/>\n"
                + "      <input name=\"oredict:ingotSoularium\"/>\n"
                + "      <input name=\"oredict:itemSilicon\"/>\n"
                + "      <input name=\"oredict:dustRedstone\"/>\n"
                + "      <input name=\"oredict:itemSilicon\"/>\n"
                + "      <output name=\"oredict:skullZombie\" amount=\"2\"/>\n"
                + "    </slicing>\n"
                + "  </recipe>\n", body);
    }

    @Test
    void sliceAndSpliceRecipeWithAnEmptySlotIsNotSent() {
        // 1.12.2's slice'n'splice reads exactly six inputs
        String xml = "<SliceAndSpliceRecipes><recipeGroup name=\"Test\"><recipe name=\"Half\" energyCost=\"5000\"><input>"
                + stack("ingotIron", 0) + stack("ingotGold", 4) + "</input><output><itemStack oreDictionary=\"ingotSteel\"/></output></recipe>"
                + "</recipeGroup></SliceAndSpliceRecipes>";
        assertNull(EnderIO1710On1122.fromXml("recipe:slicensplice", xml, "test"));
    }
}
