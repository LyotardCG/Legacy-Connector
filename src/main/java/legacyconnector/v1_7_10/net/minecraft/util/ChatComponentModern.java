package legacyconnector.v1_7_10.net.minecraft.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Contents 1.7.10 had no class for (a key's name, a score, a translation with a fallback), without style and siblings
 * ({@code IChatComponent.mcc$fromModern}); the text is resolved when asked for.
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
    public boolean equals(Object other) {
        return this == other || other instanceof ChatComponentModern that && modern.equals(that.modern) && super.equals(other);
    }

    @Override
    public int hashCode() {
        return 31 * super.hashCode() + modern.hashCode();
    }

    @Override
    protected MutableComponent mcc$self() {
        return modern.copy();
    }
}
