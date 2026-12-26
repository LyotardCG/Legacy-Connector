package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import org.kylebeep.legacyconnector.core.crossversion.VersionBridges;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The 1.7.10 side of declared version bridges ({@link VersionBridges}): before the 1.7.10 preInit each active bridge's old item and block names
 * become 1.7.10 items ({@link ItemBridge#wrapLate}) and blocks, so {@code GameRegistry.findItem} / {@code findBlock} answer them as the old
 * release did; once the hosted version's items exist, each subtype is bound to its target's modern item, and an old block name answers the
 * hosted block itself.
 */
public final class VersionBridges1710 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/VersionBridges");
    private static final String FAMILY = "1.7.10";

    private record Wrapped(VersionBridges.Bridge bridge, String name, String[] targets, boolean block) {}

    private static final Map<Item, Wrapped> WRAPPERS = new IdentityHashMap<>();
    private static boolean listening;

    private VersionBridges1710() {}

    /** Before the 1.7.10 preInit (Platform1710). */
    public static synchronized void beforePreInit() {
        for (VersionBridges.Bridge b : VersionBridges.bridges()) {
            if (!b.fromFamily().equals(FAMILY) || !VersionBridges.active(b)) continue;
            if (WRAPPERS.values().stream().anyMatch(w -> w.bridge == b)) continue;
            for (var e : b.items().entrySet()) WRAPPERS.put(ItemBridge.wrapLate(b.legacyId() + ":" + e.getKey(), e.getValue().length), new Wrapped(b, e.getKey(), e.getValue(), false));
            for (var e : b.blocks().entrySet()) {
                String name = b.legacyId() + ":" + e.getKey();
                Item wrapper = ItemBridge.wrapLate(name, e.getValue().length);
                WRAPPERS.put(wrapper, new Wrapped(b, e.getKey(), e.getValue(), true));
                // until the hosted block exists, the name answers a stand-in block whose stacks are the wrapper's
                Block placeholder = new Block(new VanillaInfo(name, -1, net.minecraft.world.level.block.Blocks.AIR));
                BlockBridge.aliasName(name, placeholder);
                ItemBridge.aliasBlockItem(placeholder, wrapper);
            }
            LOG.info("{} {} names answered by the hosted {} {}: {} items, {} blocks", b.legacyId(), FAMILY, b.toFamily(), b.hostId(), b.items().size(),
                    b.blocks().size());
            if (!listening) {
                listening = true;
                VersionBridges.onItemsReady(b.toFamily(), VersionBridges1710::bind);
            }
        }
    }

    /** The hosted version's items exist: subtypes get their modern items, old block names the hosted blocks. */
    public static synchronized void bind() {
        if (WRAPPERS.isEmpty()) return;
        int bound = 0, total = 0;
        List<String> missing = new ArrayList<>();
        for (var e : WRAPPERS.entrySet()) {
            Wrapped w = e.getValue();
            for (int meta = 0; meta < w.targets.length; meta++) {
                total++;
                var modern = VersionBridges.bound(w.bridge, w.targets[meta]);
                if (modern != null && ItemBridge.bindLate(e.getKey(), meta, modern.item(), modern.carriedMeta()) || w.block && VersionBridges.block(w.bridge, w.targets[meta]) != null) bound++;
                else missing.add(w.bridge.legacyId() + ":" + w.name + ":" + meta);
            }
            ItemBridge.finishLate(e.getKey());
            if (!w.block) continue;
            var stack = ItemBridge.toModern(e.getKey(), 1, 0);
            // a hosted block without an item (a fluid, the other half of a slab) is found by its own id
            var modernBlock = !stack.isEmpty() && stack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem
                    && stack.getItem() != net.minecraft.world.item.Items.BARRIER ? blockItem.getBlock() : VersionBridges.block(w.bridge, w.targets[0]);
            if (modernBlock == null) continue;
            Block real = BlockBridge.legacyBlock(modernBlock.defaultBlockState());
            if (real == null) continue;
            BlockBridge.aliasName(w.bridge.legacyId() + ":" + w.name, real);
            ItemBridge.aliasBlockItem(real, e.getKey());
        }
        LOG.info("Bridged {} names: {} of {} subtypes bound to hosted items{}", FAMILY, bound, total, missing.isEmpty() ? "" : "; none for " + missing);
    }

    /**
     * The item an old static field held (the loader puts this in place of a 1.7.10 add-on's read of the old release's own class,
     * {@code static} rows of {@code cross-fills.tsv}), by its registered name; null while the bridge is not active, as before its preInit.
     */
    public static Item staticItem(String name) {
        return ItemBridge.byName(name);
    }

    /** As {@link #staticItem}, for a block. */
    public static Block staticBlock(String name) {
        return BlockBridge.byName(name);
    }

    /** Whether {@code item} is a bridged name's wrapper. */
    public static synchronized boolean isBridged(Item item) {
        return WRAPPERS.containsKey(item);
    }

    /** The hosted version's {@code namespace:path:meta} of a bridged name's subtype ({@code legacyName} without the mod id), or null. */
    public static synchronized String hostedName(String legacyId, String legacyName, int meta) {
        for (Wrapped w : WRAPPERS.values()) {
            if (!w.bridge.legacyId().equalsIgnoreCase(legacyId) || !w.name.equalsIgnoreCase(legacyName)) continue;
            return VersionBridges.targetName(w.bridge, w.targets[meta >= 0 && meta < w.targets.length ? meta : 0]);
        }
        return null;
    }

    /** The hosted name of a bridged wrapper's stack, or null. */
    public static synchronized String hostedName(Item item, int meta) {
        Wrapped w = WRAPPERS.get(item);
        return w == null ? null : VersionBridges.targetName(w.bridge, w.targets[meta >= 0 && meta < w.targets.length ? meta : 0]);
    }
}
