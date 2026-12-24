package org.kylepitcock.legacyconnector.compat.enderio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** 1.7.10 slice'n'splice IMC XML as 1.12.2 recipe XML (ore dictionary names only: no game needed). */
class EnderIO1710On1122Test {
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
