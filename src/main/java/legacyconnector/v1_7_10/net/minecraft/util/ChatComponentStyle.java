package legacyconnector.v1_7_10.net.minecraft.util;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.network.chat.MutableComponent;

public abstract class ChatComponentStyle implements IChatComponent {
    protected List<IChatComponent> siblings = new ArrayList<>();
    private ChatStyle style;

    @Override
    public IChatComponent appendSibling(IChatComponent component) {
        component.getChatStyle().setParentStyle(getChatStyle());
        siblings.add(component);
        return this;
    }

    @Override
    public List<IChatComponent> getSiblings() {
        return siblings;
    }

    @Override
    public IChatComponent appendText(String text) {
        return appendSibling(new ChatComponentText(text));
    }

    @Override
    public IChatComponent setChatStyle(ChatStyle style) {
        this.style = style;
        for (IChatComponent sibling : siblings) sibling.getChatStyle().setParentStyle(getChatStyle());
        return this;
    }

    @Override
    public ChatStyle getChatStyle() {
        if (style == null) {
            style = new ChatStyle();
            for (IChatComponent sibling : siblings) sibling.getChatStyle().setParentStyle(style);
        }
        return style;
    }

    /**
     * 1.7.10's iterator over copies: every component of the given ones and of their siblings (depth first), each a copy
     * carrying a deep copy of its style, so the caller may change them without touching the originals.
     */
    public static Iterator createDeepCopyIterator(Iterable components) {
        List<IChatComponent> out = new ArrayList<>();
        for (Object o : components) {
            for (IChatComponent c : (IChatComponent) o) {
                IChatComponent copy = c.createCopy();
                copy.setChatStyle(copy.getChatStyle().createDeepCopy());
                out.add(copy);
            }
        }
        return out.iterator();
    }

    @Override
    public Iterator<IChatComponent> iterator() {
        return com.google.common.collect.Iterators.concat(java.util.Collections.<IChatComponent>singletonList(this).iterator(), createDeepCopyIterator(siblings));
    }

    @Override
    public final String getUnformattedText() {
        StringBuilder sb = new StringBuilder();
        for (IChatComponent c : this) sb.append(c.getUnformattedTextForChat());
        return sb.toString();
    }

    @Override
    public final String getFormattedText() {
        StringBuilder sb = new StringBuilder();
        for (IChatComponent c : this) {
            sb.append(c.getChatStyle().getFormattingCode()).append(c.getUnformattedTextForChat()).append(EnumChatFormatting.RESET);
        }
        return sb.toString();
    }

    /**
     * The modern component for this component alone; siblings and style are applied in {@link #mcc$toModern()}. The layer's own subclasses
     * answer their own; a mod's own component class (one extending ChatComponentStyle directly, as GTNHLib's number and fluid components do)
     * shows its {@link #getUnformattedTextForChat()}, the text 1.7.10 renders for it.
     */
    protected MutableComponent mcc$self() {
        return mcc$words(getUnformattedTextForChat(), style);
    }

    /** What stands behind a reset code: 1.7.10 wrote the style as codes in front of the text, so a reset in the text ended the style as well. */
    private static final net.minecraft.network.chat.Style MCC_RESET = net.minecraft.network.chat.Style.EMPTY.withColor(net.minecraft.ChatFormatting.WHITE)
            .withBold(false).withItalic(false).withUnderlined(false).withStrikethrough(false).withObfuscated(false);

    /**
     * Words that are going to have the style. The modern game returns to the style at a reset code; here the words behind the first one are a piece that
     * sets every format off (what a click does and the tooltip stay). No text is the word "null", as in 1.7.10.
     */
    static MutableComponent mcc$words(String text, ChatStyle style) {
        // DragonAPI font keys select a custom font only legacy drawString knows; the modern chat drops them (LegacyText)
        text = org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyText.strip(String.valueOf(text));
        for (int i = text.indexOf('\u00a7'); i >= 0 && i + 1 < text.length() && style != null; i = text.indexOf('\u00a7', i + 2)) {
            if (Character.toLowerCase(text.charAt(i + 1)) != 'r') continue;
            if (!style.mcc$shows()) break;
            return net.minecraft.network.chat.Component.literal(text.substring(0, i))
                    .append(net.minecraft.network.chat.Component.literal(text.substring(i + 2)).withStyle(MCC_RESET));
        }
        return net.minecraft.network.chat.Component.literal(text);
    }

    /** The message as 1.7.10's client printed it: each of its pieces with all its style inherits, what a click on it does and its tooltip included. */
    public static MutableComponent mcc$line(IChatComponent message) {
        MutableComponent out = net.minecraft.network.chat.Component.empty();
        for (IChatComponent piece : message) {
            ChatStyle style = piece.getChatStyle();
            out.append(mcc$words(piece.getUnformattedTextForChat(), style).withStyle(style.mcc$modern()));
        }
        return out;
    }

    /** As 1.7.10 sent it: every part with what its own style says. */
    @Override
    public MutableComponent mcc$toModern() {
        MutableComponent out = mcc$self();
        if (style != null) out = out.withStyle(style.mcc$ownModern());
        for (IChatComponent s : siblings) out.append(s.mcc$toModern());
        return out;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ChatComponentStyle that && siblings.equals(that.siblings) && getChatStyle().equals(that.getChatStyle());
    }

    /** 1.7.10 read the style's field here and failed for a component whose style nobody had asked for yet; that is left out. */
    @Override
    public int hashCode() {
        return 31 * getChatStyle().hashCode() + siblings.hashCode();
    }

    @Override
    public String toString() {
        return "BaseComponent{style=" + style + ", siblings=" + siblings + '}';
    }
}
