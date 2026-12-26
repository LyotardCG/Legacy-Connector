package legacyconnector.v1_6_4.forestry.api.core;

import legacyconnector.v1_7_10.cpw.mods.fml.common.FMLLog;
import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameRegistry;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.apache.logging.log4j.Level;

/**
 * Forestry's block lookup of 1.4.7 to 1.6.4: a field of its block list by name ({@code log1}, {@code planks}); the 1.7.10 API keeps only the item
 * lookup, which also answers blocks. The names are answered by the Forestry bridge's list of old names.
 */
public class BlockInterface {
    public static ItemStack getBlock(String ident) {
        Item item = ident == null ? null : GameRegistry.findItem("Forestry", ident);
        if (item != null) return new ItemStack(item);
        Block block = ident == null ? null : GameRegistry.findBlock("Forestry", ident);
        if (block != null) return new ItemStack(block);
        FMLLog.log(Level.WARN, "Could not retrieve Forestry block identified by: %s", ident);
        return null;
    }
}
