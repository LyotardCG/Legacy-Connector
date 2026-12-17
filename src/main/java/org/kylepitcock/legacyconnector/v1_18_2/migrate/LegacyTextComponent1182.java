package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;

/**
 * Minecraft 1.18.2's {@code TextComponent} ({@code new TextComponent("text")}; 1.19 has {@code Component.literal}). Forward stage B renames the class to
 * this one: a literal 1.21.1 component with {@link PlainTextContents}, so it serializes, compares and renders as {@code Component.literal(text)}.
 */
public class LegacyTextComponent1182 extends LegacyBaseComponent1182 {
    /** {@code TextComponent.EMPTY}. */
    public static final Component EMPTY = Component.empty();

    private final String text;

    public LegacyTextComponent1182(String text) {
        super(PlainTextContents.create(text));
        this.text = text;
    }

    /** {@code TextComponent.getText()}. */
    public String getText() {
        return text;
    }

    /** 1.18.2's {@code plainCopy()} answered the component's own class. */
    @Override
    public LegacyTextComponent1182 plainCopy() {
        return new LegacyTextComponent1182(text);
    }

    @Override
    public String toString() {
        return "TextComponent{text='" + text + "', siblings=" + getSiblings() + ", style=" + getStyle() + "}";
    }
}
