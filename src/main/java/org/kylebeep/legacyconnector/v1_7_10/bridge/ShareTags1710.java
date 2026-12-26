package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.concurrent.atomic.AtomicInteger;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import net.minecraft.nbt.CompoundTag;
import org.kylebeep.legacyconnector.core.data.CompatComponents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge 1.7.10's share tag (also used by 1.6.4 to 1.2.5 items, which run on the same shim): {@code PacketBuffer.writeItemStackToBuffer}
 * wrote a stack's NBT only when {@code item.isDamageable() || item.getShareTag()}, so an item whose {@code getShareTag()} answers false
 * crossed the network as id, count and damage alone. Mods use it to keep data off the other side. Forge 1.20.1 sends what the item's
 * {@code getShareTag(stack)} answers; for such an item that is only its damage and the layer's own metadata. Only items whose class overrides
 * {@code getShareTag} are asked. Like 1.7.10,
 * an in-memory (single-player) connection does not encode packets, so nothing changes there.
 */
public final class ShareTags1710 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Items");
    private static final AtomicInteger FAILURES = new AtomicInteger();
    private static final ClassValue<Boolean> OVERRIDES = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return org.kylebeep.legacyconnector.util.Declared.publicMethod(type, "getShareTag").getDeclaringClass() != Item.class;
            } catch (NoSuchMethodException | LinkageError e) {
                return false;
            }
        }
    };

    private ShareTags1710() {}

    /** Whether stacks of {@code item} cross the network without their tag (1.7.10's rule, asked only of items that override getShareTag). */
    static boolean hidesTag(Item item) {
        if (item == null || !OVERRIDES.get(item.getClass())) return false;
        try {
            return !(item.isDamageable() || item.getShareTag());
        } catch (RuntimeException | LinkageError e) {
            if (FAILURES.getAndIncrement() < 3) LOG.warn("getShareTag of {} failed; the stack is sent whole: {}", item.getClass().getName(), e.toString());
            return false;
        }
    }

    /** The tag to send for a stack of {@code legacy}: {@code tag} unless its legacy item keeps its tag to itself. */
    public static CompoundTag outgoing(Object legacy, CompoundTag tag) {
        return tag != null && legacy instanceof Item item && hidesTag(item) ? withoutTag(tag) : tag;
    }

    /** What a 1.7.10 stack sent beside its tag (the damage and the layer's metadata), or null when there is none of it. */
    static CompoundTag withoutTag(CompoundTag tag) {
        CompoundTag out = new CompoundTag();
        for (String key : new String[] {"Damage", CompatComponents.KEY}) if (tag.contains(key)) out.put(key, tag.get(key).copy());
        return out.isEmpty() ? null : out;
    }
}
