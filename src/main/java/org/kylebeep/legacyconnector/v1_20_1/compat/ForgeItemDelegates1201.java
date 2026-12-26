package org.kylebeep.legacyconnector.v1_20_1.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.util.Declared;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyEnchantLevelHooks;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyEnchantment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mod-specific (Quark 1.19.2/1.20.1; remove with it). Quark's mixin plugin rewrites the defaults of Forge's {@code IForgeItem.getEnchantmentLevel}
 * and {@code getAllEnchantments} so that they pass their result through its {@code ForgeItemDelegate} (the "gold tools have Fortune" module bakes
 * enchantments into gold tools there). The plugin finds those defaults by their 1.19.2 name and descriptor, which NeoForge 1.21.1's
 * {@code IItemExtension} no longer has, so it changes nothing and the baked enchantments were lost. The delegate's two methods are registered with
 * the layer's generic enchantment level hooks instead ({@link LegacyEnchantLevelHooks}, NeoForge's level event): Quark's own code still decides
 * the levels. Without Quark nothing is registered.
 */
public final class ForgeItemDelegates1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Compat");
    private static final String MOD_ID = "quark";
    private static final String DELEGATE = "vazkii.quark.mixinsupport.delegates.ForgeItemDelegate";

    private ForgeItemDelegates1201() {}

    public static void install() {
        if (!net.neoforged.fml.ModList.get().isLoaded(MOD_ID)) return;
        Class<?> delegate;
        try {
            delegate = Class.forName(DELEGATE, true, ForgeItemDelegates1201.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return;
        }
        MethodHandle level = find(delegate, "getEnchantmentLevel", int.class, ItemStack.class, LegacyEnchantment.class);
        MethodHandle all = find(delegate, "getAllEnchantments", Map.class, ItemStack.class);
        if (level != null) {
            LegacyEnchantLevelHooks.addLevel((lvl, stack, enchantment) -> {
                try {
                    return (int) level.invoke(lvl, stack, enchantment);
                } catch (RuntimeException | Error e) {
                    throw e;
                } catch (Throwable t) {
                    throw new IllegalStateException(t);
                }
            });
        }
        if (all != null) {
            LegacyEnchantLevelHooks.addAll((map, stack) -> {
                try {
                    @SuppressWarnings("unchecked")
                    Map<LegacyEnchantment, Integer> out = (Map<LegacyEnchantment, Integer>) all.invoke(map, stack);
                    return out;
                } catch (RuntimeException | Error e) {
                    throw e;
                } catch (Throwable t) {
                    throw new IllegalStateException(t);
                }
            });
        }
        LOG.info("Item enchantment delegates of {} registered with NeoForge's level event (level: {}, all: {})", MOD_ID, level != null, all != null);
    }

    /** The public static {@code name(params)} of the delegate, or null. */
    private static MethodHandle find(Class<?> owner, String name, Class<?>... params) {
        try {
            Method m = Declared.publicMethod(owner, name, params);
            if (!Modifier.isStatic(m.getModifiers())) return null;
            return MethodHandles.publicLookup().unreflect(m);
        } catch (NoSuchMethodException | IllegalAccessException | LinkageError e) {
            LOG.warn("{}.{} not found as expected; that delegate stays unused: {}", owner.getName(), name, e.toString());
            return null;
        }
    }
}
