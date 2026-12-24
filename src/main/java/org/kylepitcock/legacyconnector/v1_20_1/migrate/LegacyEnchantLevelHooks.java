package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge 1.19.2/1.20.1 code that changed the enchantment level every item reports: the result of {@code IForgeItem.getEnchantmentLevel(stack,
 * enchantment)} and {@code getAllEnchantments(stack)}, the defaults all items share (a mod rewriting those defaults, not overriding them on its own
 * items: those go through their bridges in mc-bridges.tsv). NeoForge 1.21.1 asks the same question through {@link GetEnchantmentLevelEvent}, posted
 * after the item's own answer for one enchantment and for the whole set; the modifiers registered here run there, on the legacy types, in the order
 * they were added. Nothing runs when none is registered.
 */
public final class LegacyEnchantLevelHooks {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/EnchantLevels");

    /** {@code (level so far, stack, enchantment) -> level}, as a 1.19.2 hook on {@code getEnchantmentLevel} saw it. */
    @FunctionalInterface
    public interface Level {
        int apply(int level, ItemStack stack, LegacyEnchantment enchantment);
    }

    /** {@code (enchantments so far, stack) -> enchantments}, as a 1.19.2 hook on {@code getAllEnchantments} saw them (the map may be edited in place). */
    @FunctionalInterface
    public interface All {
        Map<LegacyEnchantment, Integer> apply(Map<LegacyEnchantment, Integer> enchantments, ItemStack stack);
    }

    private static final List<Level> LEVEL = new CopyOnWriteArrayList<>();
    private static final List<All> ALL = new CopyOnWriteArrayList<>();
    /** A modifier that asks for a level itself would post the event again. */
    private static final ThreadLocal<Boolean> RUNNING = new ThreadLocal<>();
    private static volatile boolean failedOnce;

    private LegacyEnchantLevelHooks() {}

    public static void addLevel(Level modifier) {
        LEVEL.add(modifier);
    }

    public static void addAll(All modifier) {
        ALL.add(modifier);
    }

    /** NeoForge's per-stack enchantment query: the registered legacy modifiers change the levels it answers. */
    public static void onGetLevel(GetEnchantmentLevelEvent event) {
        if (LEVEL.isEmpty() && ALL.isEmpty() || RUNNING.get() != null) return;
        RUNNING.set(Boolean.TRUE);
        try {
            ItemStack stack = event.getStack();
            ItemEnchantments.Mutable enchantments = event.getEnchantments();
            Holder<Enchantment> target = event.getTargetEnchant();
            if (target != null) {
                if (LEVEL.isEmpty()) return;
                LegacyEnchantment legacy = HolderCompat.legacy(target);
                if (legacy == null) return;
                int level = enchantments.getLevel(target);
                for (Level m : LEVEL) level = m.apply(level, stack, legacy);
                enchantments.set(target, level);
                return;
            }
            if (ALL.isEmpty()) return;
            Map<LegacyEnchantment, Integer> map = new LinkedHashMap<>();
            for (Holder<Enchantment> h : enchantments.keySet()) {
                LegacyEnchantment legacy = HolderCompat.legacy(h);
                if (legacy != null) map.put(legacy, enchantments.getLevel(h));
            }
            for (All m : ALL) {
                Map<LegacyEnchantment, Integer> next = m.apply(map, stack);
                if (next != null) map = next;
            }
            // the levels the modifiers left: a missing entry is a removed enchantment, a level of 0 or less removes it as well
            Map<LegacyEnchantment, Integer> result = map;
            enchantments.removeIf(h -> {
                LegacyEnchantment legacy = HolderCompat.legacy(h);
                Integer level = legacy == null ? null : result.get(legacy);
                return legacy != null && (level == null || level <= 0);
            });
            for (Map.Entry<LegacyEnchantment, Integer> e : result.entrySet()) {
                Holder<Enchantment> h = HolderCompat.holderOrNullOf(e.getKey());
                if (h != null && e.getValue() != null) enchantments.set(h, e.getValue());
            }
        } catch (RuntimeException | LinkageError e) {
            if (!failedOnce) {
                failedOnce = true;
                LOG.warn("A legacy enchantment level hook failed; the levels stay as NeoForge computed them: {}", e.toString());
            }
        } finally {
            RUNNING.remove();
        }
    }
}
