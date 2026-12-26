package org.kylebeep.legacyconnector.core;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Names a legacy mod builds in code ({@code getItemStackDisplayName}). The game shows them, but a modern mod that reads a translation key instead of
 * the name found a key without text and showed that or the id. Such an item or block answers with the key of the mod's lang file its code took the name
 * from. Only a name put together from several texts has none: it gets the key a modern item or block would have ({@code item.<mod>.<path>},
 * {@code block.<mod>.<path>}), which is translated by asking the mod's code, in the language of the moment.
 *
 * <p>What the mod has no name for at all (a block of many kinds whose first kind is none of them: ChromatiCraft's {@code tile.LiquidEnder.name}) shows the
 * raw key in the old game. It gets a modern key too, read as words ("Liquid Ender"); the mod's own key stays without text, since mods ask for that.
 */
public final class CodeNames {
    private CodeNames() {}

    /** An item or block of a legacy mod. */
    public interface Named {
        /** The name the mod's code builds for {@code stack} (a block ignores it: itself), or null when it is the text of a key. */
        Component mcc$codeName(ItemStack stack);
    }

    /** While a name is asked for: the texts the mod's code has translated so far, with their keys. The code may also ask for the key again. */
    private static final ThreadLocal<Map<String, String>> ASKING = new ThreadLocal<>();

    /** A name and the lang key it is the text of, if any. */
    private record Built(String text, String key) {}

    /** Called by the legacy translators for every key a mod translates. Returns {@code text}. */
    public static String translated(String key, String text) {
        Map<String, String> asked = ASKING.get();
        if (asked != null && key != null && text != null && !text.equals(key)) asked.putIfAbsent(text, key);
        return text;
    }

    /** The key for {@code stack}: {@code key}, unless the item's own one leads to the name shown and {@code key} does not. */
    public static String itemKey(Named item, ItemStack stack, String key) {
        ResourceLocation id = item instanceof net.minecraft.world.item.Item i ? BuiltInRegistries.ITEM.getResourceKey(i).map(k -> k.location()).orElse(null) : null;
        return id == null ? key : choose(key, Util.makeDescriptionId("item", id), name(item, stack));
    }

    public static String blockKey(Named block, String key) {
        ResourceLocation id = block instanceof net.minecraft.world.level.block.Block b ? BuiltInRegistries.BLOCK.getResourceKey(b).map(k -> k.location()).orElse(null) : null;
        return id == null ? key : choose(key, Util.makeDescriptionId("block", id), name(block, ItemStack.EMPTY));
    }

    /** The modern keys given to what has no name, with the raw key of each. */
    private static final Map<String, String> NAMELESS = new ConcurrentHashMap<>();

    /** The words of a raw key: "tile.crystal.rainbow.name" to "Crystal Rainbow". Null when it holds none. */
    static String words(String rawKey) {
        String s = rawKey.endsWith(".name") ? rawKey.substring(0, rawKey.length() - 5) : rawKey;
        if (s.startsWith("tile.") || s.startsWith("item.")) s = s.substring(5);
        return org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyLang.readable(s.replace('.', '_'));
    }

    private static String choose(String key, String own, Built built) {
        if (built == null) {
            if (ASKING.get() != null || !Language.getInstance().getOrDefault(key, key).equals(key) || words(key) == null
                    || org.kylebeep.legacyconnector.core.pack.GeneratedTranslations.get("en_US", key) != null) return key;
            NAMELESS.put(own, key);
            return own;
        }
        String name = built.text(), text = Language.getInstance().getOrDefault(key, key);
        if (name.equals(text)) return key;
        if (built.key() != null) return built.key();
        // a name that depends on the stack's data (a tool named by its parts) is neither key's: the mod's own text is the better general name
        return text.equals(key) || name.equals(text(own)) ? own : key;
    }

    private static Built name(Named named, ItemStack stack) {
        if (ASKING.get() != null) return null;
        Map<String, String> asked = new HashMap<>();
        ASKING.set(asked);
        try {
            Component name = named.mcc$codeName(stack);
            String text = name == null ? null : name.getString();
            // a mod that names some of its blocks only answers for the others with the raw key it found nothing for
            return text == null || text.isBlank() || text.endsWith(".name") && text.indexOf(' ') < 0 ? null : new Built(text, asked.get(text));
        } catch (RuntimeException | LinkageError e) {
            return null; // the key as before
        } finally {
            ASKING.remove();
        }
    }

    /** The text of a key made here, or null for any other. O(1). */
    public static String text(String key) {
        boolean item = key.startsWith("item.");
        if (!item && !key.startsWith("block.")) return null;
        String raw = NAMELESS.get(key);
        if (raw != null) return words(raw);
        int start = item ? 5 : 6, dot = key.indexOf('.', start);
        if (dot < 0) return null;
        String mod = key.substring(start, dot), path = key.substring(dot + 1);
        String text = textOf(item, ResourceLocation.tryBuild(mod, path));
        // makeDescriptionId writes a slash of the id as a dot
        return text != null || path.indexOf('.') < 0 ? text : textOf(item, ResourceLocation.tryBuild(mod, path.replace('.', '/')));
    }

    private static String textOf(boolean item, ResourceLocation id) {
        if (id == null) return null;
        Built built = item ? BuiltInRegistries.ITEM.getOptional(id).map(i -> i instanceof Named n ? name(n, new ItemStack(i)) : null).orElse(null)
                : BuiltInRegistries.BLOCK.getOptional(id).map(b -> b instanceof Named n ? name(n, ItemStack.EMPTY) : null).orElse(null);
        if (built != null) return built.text();
        // a server without the languages sent the modern key of something that has a text here, or that was not asked for yet
        String key = item ? BuiltInRegistries.ITEM.getOptional(id).filter(i -> i instanceof Named).map(net.minecraft.world.item.Item::getDescriptionId).orElse(null)
                : BuiltInRegistries.BLOCK.getOptional(id).filter(b -> b instanceof Named).map(net.minecraft.world.level.block.Block::getDescriptionId).orElse(null);
        if (key == null) return null;
        String raw = NAMELESS.get(key);
        return raw != null ? words(raw) : key.equals(Util.makeDescriptionId(item ? "item" : "block", id)) ? null : Language.getInstance().getOrDefault(key, null);
    }
}
