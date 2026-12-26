package org.kylebeep.legacyconnector.compat.backport;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge;
import org.kylebeep.legacyconnector.v1_7_10.bridge.ItemBridge;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaEquivalents;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo;

/**
 * What 1.7.10 code sees of the copies {@link BackportSwitches} switched off. A copy its mod still registers (its own content or another mod's needs it) stands
 * for the game's block or item. One it does not register is still found by its old name ({@code GameRegistry.findBlock}, {@code findItem}, stacks saved inside
 * other mods' machines): as the game's block or item, with the mod's metadata.
 */
public final class BackportStandIns1710 {
    private static final Map<String, Block> BLOCKS = new HashMap<>();
    private static final Map<String, Item> ITEMS = new HashMap<>();

    private BackportStandIns1710() {}

    /** A mod registered {@code block} as {@code legacyName}. */
    public static void registered(Block block, String legacyName) {
        BackportIds.Entry e = BackportIds.block(legacyName);
        if (e != null) VanillaEquivalents.standFor(block, e.states);
    }

    /** A mod registered {@code item} as {@code legacyName}; true when it stands for the game's item now. */
    public static boolean registered(Item item, String legacyName) {
        if (item instanceof legacyconnector.v1_7_10.net.minecraft.item.ItemBlock) return false; // through its block
        BackportIds.Entry e = BackportIds.item(legacyName);
        if (e == null) return false;
        // the plain ones read back as the mod's item, so its own checks still match; a tool or armour piece is the game's own to everybody
        boolean plain = e.items == null && !new net.minecraft.world.item.ItemStack(e.any).isDamageableItem();
        VanillaEquivalents.standFor(item, e::item, plain ? Map.of(e.any, 0) : Map.of());
        return true;
    }

    /** The block a mod left out under {@code legacyName} ("mod:name"), or null when it is none of the copies. */
    public static synchronized Block block(String legacyName) {
        BackportIds.Entry e = BackportIds.block(legacyName);
        if (e == null || BackportSwitches.offBefore(e.mod, e.switches)) return null;
        String name = e.mod + ":" + e.name;
        Block known = BLOCKS.get(name);
        if (known != null) return known;
        net.minecraft.world.level.block.Block only = e.onlyBlock();
        // one block of the game: the block everyone else sees too, unless that one already has other metadata (the plain daylight detector for the inverted one)
        Block made = only == null ? null : BlockBridge.rawLegacyBlock(only.defaultBlockState());
        boolean old = true; // 1.7.10 had all of these states: its own block
        for (BlockState s : e.states) old &= VanillaEquivalents.in1710(s);
        if (made != null && old) {
            BLOCKS.put(name, made);
            return made;
        }
        // several blocks (all colours of concrete): one that tells them apart by metadata, as the mod's did
        if (made == null || made.mcc$vanilla == null || made.mcc$vanilla.legacyId() >= 0 || VanillaEquivalents.state(made, 0) != null) {
            made = new Block(new VanillaInfo(name, -1, e.states[0].getBlock()));
        }
        BLOCKS.put(name, made);
        VanillaEquivalents.standFor(made, e.states);
        VanillaEquivalents.readAs(made, e.states);
        if (only == null) {
            Item item = ItemBridge.fromBlock(made);
            if (item != null) {
                item.setHasSubtypes(true);
                VanillaEquivalents.standFor(item, e::item, damages(e));
                ItemBridge.standInAdded();
            }
        }
        return made;
    }

    /** The item a mod left out under {@code legacyName}, or null. */
    public static synchronized Item item(String legacyName) {
        BackportIds.Entry e = BackportIds.item(legacyName);
        if (e == null || BackportSwitches.offBefore(e.mod, e.switches)) return null;
        String name = e.mod + ":" + e.name;
        if (e.block) {
            Block b = block(legacyName);
            return b == null ? null : ItemBridge.fromBlock(b);
        }
        Item known = ITEMS.get(name);
        if (known != null) return known;
        Item made;
        if (e.items == null) {
            made = ItemBridge.legacyOfVanilla(e.any);
        } else {
            made = new Item(new VanillaInfo(name, -1, e.item(0)));
            made.setHasSubtypes(true);
            VanillaEquivalents.standFor(made, e::item, damages(e));
            ItemBridge.standInAdded();
        }
        ITEMS.put(name, made);
        return made;
    }

    private static Map<net.minecraft.world.item.Item, Integer> damages(BackportIds.Entry e) {
        Map<net.minecraft.world.item.Item, Integer> out = new HashMap<>();
        if (e.block) {
            for (int m = 0; m < 16; m++) {
                BlockState s = e.states[m];
                if (s != null && s.getBlock().asItem() != net.minecraft.world.item.Items.AIR) out.putIfAbsent(s.getBlock().asItem(), m);
            }
        } else if (e.items != null) {
            new java.util.TreeMap<>(e.items).forEach((damage, item) -> out.putIfAbsent(item, damage));
        }
        return out;
    }
}
