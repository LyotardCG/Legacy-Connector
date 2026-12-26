package legacyconnector.v1_7_10.net.minecraft.util;

public class ChatComponentText extends ChatComponentStyle {
    private final String text;

    public ChatComponentText(String text) {
        this.text = text;
    }

    public String getChatComponentText_TextValue() {
        return text;
    }

    @Override
    public String getUnformattedTextForChat() {
        return text;
    }

    @Override
    public IChatComponent createCopy() {
        ChatComponentText copy = new ChatComponentText(text);
        copy.setChatStyle(getChatStyle().createShallowCopy());
        for (IChatComponent s : getSiblings()) copy.appendSibling(s.createCopy());
        return copy;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ChatComponentText that && text.equals(that.getChatComponentText_TextValue()) && super.equals(other);
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }

    @Override
    public String toString() {
        return "TextComponent{text='" + text + "', siblings=" + siblings + ", style=" + getChatStyle() + '}';
    }
}
