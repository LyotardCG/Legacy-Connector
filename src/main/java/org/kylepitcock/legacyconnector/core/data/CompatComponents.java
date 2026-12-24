package org.kylepitcock.legacyconnector.core.data;

import net.minecraft.world.item.ItemStack;

/**
 * Legacy state no modern stack field expresses. Forge 1.20.1 has no data components, so it is a key of the stack's NBT tag
 * (saved and synced with the tag); the legacy views hide the key from legacy code ({@link #KEY}).
 */
public final class CompatComponents {
    /**
     * Legacy item metadata for subtypes that were not flattened into their own modern item (for example values a
     * mod only creates at runtime).
     */
    public static final String KEY = "legacyconnector:legacy_meta";


    private CompatComponents() {}

    public static Integer get(ItemStack stack) {
        var tag = stack.getTag();
        return tag != null && tag.contains(KEY, 99) ? tag.getInt(KEY) : null;
    }

    public static int getOrDefault(ItemStack stack, int fallback) {
        Integer meta = get(stack);
        return meta == null ? fallback : meta;
    }

    public static void set(ItemStack stack, int meta) {
        stack.getOrCreateTag().putInt(KEY, meta);
    }

    public static void remove(ItemStack stack) {
        var tag = stack.getTag();
        if (tag == null || !tag.contains(KEY)) return;
        tag.remove(KEY);
        if (tag.isEmpty()) stack.setTag(null);
    }
}
