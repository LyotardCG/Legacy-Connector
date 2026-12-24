package org.kylepitcock.legacyconnector.v1_16_5.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyEnchantLevelHooks;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyEnchantment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * MOD COMPAT (Elemental Craft 1.16.5, checked against 2.7.17; mod id "elementalcraft"; remove with it). The mod's tool infusions add enchantment
 * levels: two injections into 1.16's {@code EnchantmentHelper.runIterationOnItem} (the loop behind every per-enchantment bonus: damage,
 * protection, ...) passed the id string the loop read through a thread local and added {@code ToolInfusionHelper.getInfusionEnchantmentLevel(stack,
 * enchantment)} to the level it read. 1.21.1's loop reads the enchantment component and stores neither, so no injection point is left (the layer drops
 * both injections, see the report). The same loop takes the stack's enchantments from {@code getAllEnchantments}, whose levels NeoForge's
 * {@code GetEnchantmentLevelEvent} lets mods change: the mod's own helper is registered there through the generic hooks
 * ({@link LegacyEnchantLevelHooks}), adding its level to each enchantment the stack has, as the loop did. Without the mod nothing is registered.
 */
public final class ToolInfusionLevels1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Compat");
    private static final String MOD_ID = "elementalcraft";
    private static final String HELPER = "sirttas.elementalcraft.infusion.tool.ToolInfusionHelper";

    private ToolInfusionLevels1165() {}

    public static void install() {
        // FML's mod list (a mod FML dropped does not count), with the layer's loading-list fallback should this ever run before the list exists
        if (!legacyconnector.v1_20_1.ForgeApiTail1201.modListIsLoaded(net.neoforged.fml.ModList.get(), MOD_ID)) return;
        MethodHandle level = find();
        if (level == null) return;
        LegacyEnchantLevelHooks.addAll((map, stack) -> {
            for (Map.Entry<LegacyEnchantment, Integer> e : map.entrySet()) {
                int extra;
                try {
                    extra = (int) level.invoke(stack, e.getKey());
                } catch (RuntimeException | Error x) {
                    throw x;
                } catch (Throwable t) {
                    throw new IllegalStateException(t);
                }
                if (extra != 0) e.setValue(e.getValue() + extra);
            }
            return map;
        });
        LOG.info("{}: tool infusion enchantment levels hooked into NeoForge's enchantment level event", MOD_ID);
    }

    /** {@code ToolInfusionHelper.getInfusionEnchantmentLevel(ItemStack, Enchantment)} as the layer translated it (the enchantment is a legacy one). */
    static MethodHandle find() {
        try {
            Class<?> helper = Class.forName(HELPER, true, ToolInfusionLevels1165.class.getClassLoader());
            for (Method m : helper.getMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (m.getName().equals("getInfusionEnchantmentLevel") && Modifier.isStatic(m.getModifiers()) && m.getReturnType() == int.class
                        && p.length == 2 && p[0] == ItemStack.class && p[1].isAssignableFrom(LegacyEnchantment.class)) {
                    return MethodHandles.publicLookup().unreflect(m);
                }
            }
            LOG.warn("{}: ToolInfusionHelper.getInfusionEnchantmentLevel(ItemStack, Enchantment) not found; tool infusions add no enchantment levels", MOD_ID);
        } catch (ClassNotFoundException | IllegalAccessException | LinkageError e) {
            LOG.warn("{}: tool infusion levels not hooked: {}", MOD_ID, e.toString());
        }
        return null;
    }
}
