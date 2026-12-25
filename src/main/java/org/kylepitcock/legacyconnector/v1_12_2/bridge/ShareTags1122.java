package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122BlockCore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge 1.12's share tag: what a stack's NBT looks like on the other side of the network. {@code PacketBuffer.writeItemStack} wrote
 * {@code getNBTShareTag(stack)} (only when {@code isDamageable() || getShareTag()}), and {@code readItemStack} handed the received tag to
 * {@code readNBTShareTag(stack, nbt)}. Mods hide data from clients or reshape it this way. Forge 1.20.1 asks the modern item the same two
 * questions ({@code getShareTag}, {@code readShareTag}); for a hosted item whose class changes either side, the keys that come from the
 * stack's legacy NBT are those of the share tag, or what the mod's {@code readNBTShareTag} makes of them. The layer's own keys (subtype
 * metadata, damage) cross unchanged. Like 1.12, nothing happens on an
 * in-memory (single-player) connection, which does not encode packets.
 */
public final class ShareTags1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Items");
    private static final Map<Class<?>, Boolean> WRITES = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Boolean> READS = new ConcurrentHashMap<>();
    private static int failures;

    private ShareTags1122() {}

    /** The item changes what is sent (overrides getNBTShareTag or getShareTag). */
    static boolean writesOwnTag(Item item) {
        return item != null && WRITES.computeIfAbsent(item.getClass(), c -> Legacy1122BlockCore.overrides(item, "getNBTShareTag", legacyconnector.v1_12_2.net.minecraft.item.ItemStack.class)
                || Legacy1122BlockCore.overrides(item, "getShareTag"));
    }

    /** The item changes what is kept of a received tag (overrides readNBTShareTag). */
    static boolean readsOwnTag(Item item) {
        return item != null && READS.computeIfAbsent(item.getClass(), c -> Legacy1122BlockCore.overrides(item, "readNBTShareTag",
                legacyconnector.v1_12_2.net.minecraft.item.ItemStack.class, NBTTagCompound.class));
    }

    /** The tag to send for a stack of {@code item} (its own tag unless the item writes its own share tag). */
    public static CompoundTag outgoing(Item item, ItemStack stack) {
        if (stack.isEmpty() || !writesOwnTag(item)) return stack.getTag();
        try {
            var legacyStack = Stacks1122.fromModern(stack);
            NBTTagCompound share = item.isDamageable() || item.getShareTag() ? item.getNBTShareTag(legacyStack) : null;
            var shared = legacyStack.copy();
            shared.setTagCompound(share == null ? null : share.copy());
            return replaceLegacyTag(stack, legacyStack, shared);
        } catch (RuntimeException | LinkageError e) {
            if (failures++ < 3) LOG.warn("The share tag of {} could not be made; the stack is sent whole: {}", item.getClass().getName(), e.toString());
            return stack.getTag();
        }
    }

    /** Puts a received tag on its stack, through the item's readNBTShareTag when it has its own. */
    public static void incoming(Item item, ItemStack stack, CompoundTag tag) {
        stack.setTag(tag);
        if (stack.isEmpty() || !readsOwnTag(item)) return;
        try {
            var legacyStack = Stacks1122.fromModern(stack);
            NBTTagCompound received = legacyStack.getTagCompound();
            var kept = legacyStack.copy();
            kept.setTagCompound(null);
            item.readNBTShareTag(kept, received == null ? null : received.copy());
            stack.setTag(replaceLegacyTag(stack, legacyStack, kept));
        } catch (RuntimeException | LinkageError e) {
            if (failures++ < 3) LOG.warn("readNBTShareTag of {} failed; the stack is kept as received: {}", item.getClass().getName(), e.toString());
        }
    }

    /**
     * The tag of {@code modern} with what comes from its legacy NBT taken from {@code replacement} (the same legacy stack with other NBT). The
     * keys that come from the NBT are those that differ from the stack converted without any; the layer's own keys and the damage stay.
     */
    private static CompoundTag replaceLegacyTag(ItemStack modern, legacyconnector.v1_12_2.net.minecraft.item.ItemStack legacyStack,
            legacyconnector.v1_12_2.net.minecraft.item.ItemStack replacement) {
        var bareLegacy = legacyStack.copy();
        bareLegacy.setTagCompound(null);
        var bareModern = Stacks1122.toModern(bareLegacy);
        var newModern = Stacks1122.toModern(replacement);
        if (bareModern.getItem() != modern.getItem() || newModern.getItem() != modern.getItem()) return modern.getTag();
        return merge(tag(modern), tag(Stacks1122.toModern(legacyStack)), tag(bareModern), tag(newModern));
    }

    /** {@code own} without the keys {@code full} has beyond {@code bare}, and with those {@code next} has beyond it; null when nothing is left. */
    static CompoundTag merge(CompoundTag own, CompoundTag full, CompoundTag bare, CompoundTag next) {
        CompoundTag out = own.copy();
        for (String key : full.getAllKeys()) if (!full.get(key).equals(bare.get(key))) out.remove(key);
        for (String key : next.getAllKeys()) if (!next.get(key).equals(bare.get(key))) out.put(key, next.get(key).copy());
        return out.isEmpty() ? null : out;
    }

    private static CompoundTag tag(ItemStack stack) {
        return stack.getTag() == null ? new CompoundTag() : stack.getTag();
    }
}
