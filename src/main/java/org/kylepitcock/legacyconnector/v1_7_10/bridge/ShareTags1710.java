package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_7_10.adapter.LegacyItemHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge 1.7.10's share tag (also used by 1.6.4 to 1.2.5 items, which run on the same shim): {@code PacketBuffer.writeItemStackToBuffer}
 * wrote a stack's NBT only when {@code item.isDamageable() || item.getShareTag()}, so an item whose {@code getShareTag()} answers false
 * crossed the network as id, count and damage alone. Mods use it to keep data off the other side. In 1.21.1 a stack crosses as its
 * component patch ({@code ItemStack.OPTIONAL_STREAM_CODEC}); for such an item the components that hold what its 1.7.10 tag held (the custom
 * data and the vanilla components the legacy tag carries or mirrors, see {@link ComponentCarrier}) are left out. Its damage, the layer's
 * own components and other modern mods' components still cross. Only items whose class overrides {@code getShareTag} are asked. Like 1.7.10,
 * an in-memory (single-player) connection does not encode packets, so nothing changes there.
 */
public final class ShareTags1710 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Items");
    private static final AtomicInteger FAILURES = new AtomicInteger();
    private static final ClassValue<Boolean> OVERRIDES = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return type.getMethod("getShareTag").getDeclaringClass() != Item.class;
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

    /** The component patch to send for a stack: {@code original} unless its legacy item keeps its tag to itself. */
    public static DataComponentPatch outgoing(ItemStack stack, DataComponentPatch original) {
        if (stack == null || stack.isEmpty() || original.isEmpty() || !(stack.getItem() instanceof LegacyItemHolder holder)) return original;
        if (!(holder.legacyItem() instanceof Item item) || !hidesTag(item)) return original;
        return withoutTag(original);
    }

    /** {@code patch} without the components set from a legacy tag; removals and every other component stay. */
    static DataComponentPatch withoutTag(DataComponentPatch patch) {
        boolean any = false;
        for (Map.Entry<DataComponentType<?>, Optional<?>> e : patch.entrySet()) {
            if (e.getValue().isPresent() && ComponentCarrier.fromLegacyTag(e.getKey())) {
                any = true;
                break;
            }
        }
        if (!any) return patch;
        DataComponentPatch.Builder out = DataComponentPatch.builder();
        for (Map.Entry<DataComponentType<?>, Optional<?>> e : patch.entrySet()) {
            if (e.getValue().isEmpty()) out.remove(e.getKey());
            else if (!ComponentCarrier.fromLegacyTag(e.getKey())) put(out, e.getKey(), e.getValue().get());
        }
        return out.build();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void put(DataComponentPatch.Builder out, DataComponentType type, Object value) {
        out.set(type, value);
    }
}
