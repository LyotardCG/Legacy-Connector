package legacyconnector.v1_12_2.mcp.mobius.waila.utils;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.ModContainer;

/** Waila's "which mod is this from": the container of a mod id, and the name of the mod an item belongs to (Minecraft's when no mod has the id). */
public class ModIdentification {
    public static Map<String, ModContainer> containers = new HashMap<>();

    public static String nameFromStack(ItemStack stack) {
        if (stack.isEmpty()) return "";
        String id = stack.getItem().getCreatorModId(stack);
        ModContainer legacy = findModContainer(id);
        if (id != null && !id.equalsIgnoreCase(legacy.getModId())) {
            // Forge's list held every mod; the modern mods beside the legacy ones are in NeoForge's
            var modern = net.minecraftforge.fml.ModList.get();
            var container = modern == null ? null : modern.getModContainerById(id).orElse(null);
            if (container != null) return container.getModInfo().getDisplayName();
        }
        return legacy.getName();
    }

    public static ModContainer findModContainer(String modID) {
        ModContainer known = containers.get(modID);
        if (known != null) return known;
        ModContainer found = null;
        for (ModContainer container : Loader.instance().getModList()) {
            if (modID != null && modID.equalsIgnoreCase(container.getModId())) {
                found = container;
                break;
            }
        }
        if (found == null) found = Loader.instance().getMinecraftModContainer();
        containers.put(modID, found);
        return found;
    }
}
