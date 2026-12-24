package org.kylepitcock.legacyconnector.vb1_7_3.client;

import java.util.regex.Pattern;

/** A Beta client player's chat line sent to the server it is joined to (Beta's EntityClientPlayerMP chat packet). */
public final class ChatClientB173 {
    /** Beta's {@code /give <player> <id> [count [damage]]}: numeric ids, as client mods (TooManyItems' give command) format it. */
    private static final Pattern BETA_GIVE = Pattern.compile("/give (\\S+) (\\d{1,5})(?: (\\d{1,3}))?(?: (\\d{1,5}))?\\s*");

    private ChatClientB173() {}

    /** A line starting with "/" goes as a command (the server parses it), any other as chat; nothing without a connection. */
    public static void send(String message) {
        var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
        if (connection == null || message.isBlank()) return;
        String line = message.length() > 256 ? message.substring(0, 256) : message;
        if (line.startsWith("/")) connection.sendCommand(command(line, connection.registryAccess()).substring(1));
        else connection.sendChat(line);
    }

    /**
     * The command as a modern server reads it. A Beta {@code /give} with a numeric id becomes {@code /give <player> <item>[components]
     * <count>} for the item the layer hosts that id (and damage) as; any other command, and an id no item answers, is sent unchanged.
     */
    static String command(String line, net.minecraft.core.HolderLookup.Provider registries) {
        var m = BETA_GIVE.matcher(line);
        if (!m.matches()) return line;
        int id = Integer.parseInt(m.group(2));
        int count = m.group(3) == null ? 1 : Math.max(1, Integer.parseInt(m.group(3)));
        int damage = m.group(4) == null ? 0 : Integer.parseInt(m.group(4));
        net.minecraft.world.item.ItemStack stack;
        try {
            stack = org.kylepitcock.legacyconnector.vb1_7_3.StacksB173.toModern(id, count, damage);
        } catch (RuntimeException | LinkageError unknown) {
            return line;
        }
        if (stack.isEmpty()) return line;
        String components = components(stack, registries);
        if (components == null) return line;
        String item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()) + components;
        return "/give " + m.group(1) + " " + item + " " + count;
    }

    /** The stack's component changes in the item argument's syntax ({@code [name=snbt,!removed]}), "" without any, null when one can't be written. */
    private static String components(net.minecraft.world.item.ItemStack stack, net.minecraft.core.HolderLookup.Provider registries) {
        var patch = stack.getComponentsPatch();
        if (patch.isEmpty()) return "";
        com.mojang.serialization.DynamicOps<net.minecraft.nbt.Tag> ops = registries == null ? net.minecraft.nbt.NbtOps.INSTANCE
                : registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var parts = new java.util.ArrayList<String>();
        for (var entry : patch.entrySet()) {
            var type = entry.getKey();
            var key = net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            if (key == null) return null;
            if (entry.getValue().isEmpty()) {
                parts.add("!" + key);
                continue;
            }
            String encoded = encode(type, entry.getValue().get(), ops);
            if (encoded == null) return null;
            parts.add(key + "=" + encoded);
        }
        return "[" + String.join(",", parts) + "]";
    }

    @SuppressWarnings("unchecked")
    private static <T> String encode(net.minecraft.core.component.DataComponentType<T> type, Object value,
            com.mojang.serialization.DynamicOps<net.minecraft.nbt.Tag> ops) {
        var codec = type.codec();
        if (codec == null) return null;
        return codec.encodeStart(ops, (T) value).result().map(net.minecraft.nbt.Tag::toString).orElse(null);
    }
}
