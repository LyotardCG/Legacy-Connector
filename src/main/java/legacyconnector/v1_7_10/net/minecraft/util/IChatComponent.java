package legacyconnector.v1_7_10.net.minecraft.util;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public interface IChatComponent extends Iterable<IChatComponent> {
    IChatComponent setChatStyle(ChatStyle style);

    ChatStyle getChatStyle();

    IChatComponent appendText(String text);

    IChatComponent appendSibling(IChatComponent component);

    String getUnformattedTextForChat();

    String getUnformattedText();

    String getFormattedText();

    List<IChatComponent> getSiblings();

    IChatComponent createCopy();

    /** Converts the whole legacy component tree to a modern component. */
    MutableComponent mcc$toModern();

    static IChatComponent mcc$fromModern(Component component) {
        // a text or translation as 1.7.10's own class (a translation resolves when read: the language may not be loaded yet), anything else (a key's name,
        // a score) inside a wrapper; the style and the siblings of all of them are the component's
        IChatComponent out;
        if (component.getContents() instanceof net.minecraft.network.chat.contents.LiteralContents text) {
            out = new ChatComponentText(text.text());
        } else if (component.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents line && line.getFallback() == null) {
            // an array of any object: the modern game passes a player's line as Component[], which takes no old text (nor what a mod puts in)
            Object[] args = java.util.Arrays.copyOf(line.getArgs(), line.getArgs().length, Object[].class);
            for (int i = 0; i < args.length; i++) if (args[i] instanceof Component c) args[i] = mcc$fromModern(c);
            out = new ChatComponentTranslation(line.getKey(), args);
        } else {
            out = new ChatComponentModern(MutableComponent.create(component.getContents()));
        }
        out.setChatStyle(ChatStyle.mcc$of(component.getStyle()));
        for (Component sibling : component.getSiblings()) out.appendSibling(mcc$fromModern(sibling));
        return out;
    }

    /**
     * The JSON form of components (commands, books, packets); also the Gson adapter mods register for components
     * (the conversion goes through the modern component codec).
     */
    class Serializer implements com.google.gson.JsonDeserializer<IChatComponent>, com.google.gson.JsonSerializer<IChatComponent> {
        @Override
        public IChatComponent deserialize(com.google.gson.JsonElement json, java.lang.reflect.Type type, com.google.gson.JsonDeserializationContext context) {
            if (json == null || json.isJsonNull()) return null;
            Component c = Component.Serializer.fromJson(json);
            return mcc$fromModern(c == null ? Component.empty() : c);
        }

        @Override
        public com.google.gson.JsonElement serialize(IChatComponent component, java.lang.reflect.Type type, com.google.gson.JsonSerializationContext context) {
            return com.google.gson.JsonParser.parseString(componentToJson(component));
        }

        public static IChatComponent jsonToComponent(String json) {
            Component c = Component.Serializer.fromJson(json);
            return mcc$fromModern(c == null ? Component.empty() : c);
        }

        public static String componentToJson(IChatComponent component) {
            return Component.Serializer.toJson(component.mcc$toModern());
        }
    }
}
