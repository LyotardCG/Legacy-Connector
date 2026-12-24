package legacyconnector.v1_7_10.net.minecraft.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * A modern component read from JSON ({@code IChatComponent.Serializer}); its text is resolved when asked for, not when parsed, so a
 * {@code {"translate": key}} read while a mod loads (before the language is loaded) still shows the translation later.
 */
public class ChatComponentModern extends ChatComponentStyle {
    private final Component modern;

    public ChatComponentModern(Component modern) {
        this.modern = modern;
    }

    @Override
    public String getUnformattedTextForChat() {
        return modern.getString();
    }

    @Override
    public IChatComponent createCopy() {
        ChatComponentModern copy = new ChatComponentModern(modern);
        copy.setChatStyle(getChatStyle().createShallowCopy());
        for (IChatComponent s : getSiblings()) copy.appendSibling(s.createCopy());
        return copy;
    }

    @Override
    protected MutableComponent mcc$self() {
        return modern.copy().withStyle(modern.getStyle());
    }
}
