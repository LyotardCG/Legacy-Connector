package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/**
 * Minecraft 1.15.2's {@code Style} (forward stage A0 renames the class to this one). 1.15's style was MUTABLE: {@code component.getStyle().setColor(RED)}
 * coloured the component, and {@code new Style().setBold(true)} built one step by step; 1.16 made {@link Style} immutable ({@code withColor} answers a
 * copy), so renaming the setters would silently drop every in-place change. This class keeps 1.15's behaviour: a style read from a component
 * ({@link Text1152#getStyle}) is bound to it and writes every change back ({@link MutableComponent#setStyle}); {@link #toHost} is the 1.21.1 style.
 * Unset values are null and inherited, as in 1.15; the parent chain ({@code inheritFrom}) resolves when the 1.21.1 style is made.
 */
public class LegacyStyle1152 {
    private LegacyStyle1152 parent;
    private ChatFormatting color;
    private Boolean bold;
    private Boolean italic;
    private Boolean underlined;
    private Boolean strikethrough;
    private Boolean obfuscated;
    private ClickEvent clickEvent;
    private HoverEvent hoverEvent;
    private String insertion;
    /** The component this style was read from: every change is written back to it. */
    private transient MutableComponent owner;
    /** What the 1.21.1 style had that 1.15 could not say (a colour without a formatting code, a font): kept through a round trip. */
    private transient Style base = Style.EMPTY;

    public LegacyStyle1152() {}

    /** A 1.15 view of a 1.21.1 style (unbound). */
    public static LegacyStyle1152 of(Style s) {
        LegacyStyle1152 out = new LegacyStyle1152();
        if (s == null) return out;
        out.base = s;
        TextColor c = s.getColor();
        if (c != null) {
            for (ChatFormatting f : ChatFormatting.values()) {
                if (f.isColor() && f.getColor() != null && f.getColor() == c.getValue()) {
                    out.color = f;
                    break;
                }
            }
        }
        // 1.21.1 keeps unset flags private; a set false flag reads as unset here (the same look on a component without a parent style)
        out.bold = s.isBold() ? Boolean.TRUE : null;
        out.italic = s.isItalic() ? Boolean.TRUE : null;
        out.underlined = s.isUnderlined() ? Boolean.TRUE : null;
        out.strikethrough = s.isStrikethrough() ? Boolean.TRUE : null;
        out.obfuscated = s.isObfuscated() ? Boolean.TRUE : null;
        out.clickEvent = s.getClickEvent();
        out.hoverEvent = s.getHoverEvent();
        out.insertion = s.getInsertion();
        return out;
    }

    /** The style of a component, bound to it: setters write back. */
    static LegacyStyle1152 bound(MutableComponent owner) {
        LegacyStyle1152 out = of(owner.getStyle());
        out.owner = owner;
        return out;
    }

    /** The 1.21.1 style this one stands for (parents resolved). */
    public Style toHost() {
        Style s = parent != null ? parent.toHost() : base;
        if (color != null) s = s.withColor(color);
        else if (parent == null && base.getColor() != null) s = s.withColor(base.getColor());
        if (bold != null) s = s.withBold(bold);
        if (italic != null) s = s.withItalic(italic);
        if (underlined != null) s = s.withUnderlined(underlined);
        if (strikethrough != null) s = s.withStrikethrough(strikethrough);
        if (obfuscated != null) s = s.withObfuscated(obfuscated);
        if (clickEvent != null) s = s.withClickEvent(clickEvent);
        if (hoverEvent != null) s = s.withHoverEvent(hoverEvent);
        if (insertion != null) s = s.withInsertion(insertion);
        return s;
    }

    /** The 1.21.1 style of a 1.15 one (null: empty). */
    public static Style toHost(LegacyStyle1152 s) {
        return s == null ? Style.EMPTY : s.toHost();
    }

    private LegacyStyle1152 changed() {
        if (owner != null) owner.setStyle(toHost());
        return this;
    }

    // ------------------------------------------------------------------ 1.15's getters: resolved through the parent chain

    public ChatFormatting getColor() {
        return color != null ? color : parent != null ? parent.getColor() : null;
    }

    public boolean isBold() {
        return bold != null ? bold : parent != null && parent.isBold();
    }

    public boolean isItalic() {
        return italic != null ? italic : parent != null && parent.isItalic();
    }

    public boolean isStrikethrough() {
        return strikethrough != null ? strikethrough : parent != null && parent.isStrikethrough();
    }

    public boolean isUnderlined() {
        return underlined != null ? underlined : parent != null && parent.isUnderlined();
    }

    public boolean isObfuscated() {
        return obfuscated != null ? obfuscated : parent != null && parent.isObfuscated();
    }

    public boolean isEmpty() {
        return bold == null && italic == null && strikethrough == null && underlined == null && obfuscated == null && color == null
                && clickEvent == null && hoverEvent == null && insertion == null;
    }

    public ClickEvent getClickEvent() {
        return clickEvent != null ? clickEvent : parent != null ? parent.getClickEvent() : null;
    }

    public HoverEvent getHoverEvent() {
        return hoverEvent != null ? hoverEvent : parent != null ? parent.getHoverEvent() : null;
    }

    public String getInsertion() {
        return insertion != null ? insertion : parent != null ? parent.getInsertion() : null;
    }

    // ------------------------------------------------------------------ 1.15's setters: change this object (and its component)

    public LegacyStyle1152 setColor(ChatFormatting c) {
        color = c;
        return changed();
    }

    public LegacyStyle1152 setBold(Boolean b) {
        bold = b;
        return changed();
    }

    public LegacyStyle1152 setItalic(Boolean b) {
        italic = b;
        return changed();
    }

    public LegacyStyle1152 setStrikethrough(Boolean b) {
        strikethrough = b;
        return changed();
    }

    public LegacyStyle1152 setUnderlined(Boolean b) {
        underlined = b;
        return changed();
    }

    public LegacyStyle1152 setObfuscated(Boolean b) {
        obfuscated = b;
        return changed();
    }

    public LegacyStyle1152 setClickEvent(ClickEvent e) {
        clickEvent = e;
        return changed();
    }

    public LegacyStyle1152 setHoverEvent(HoverEvent e) {
        hoverEvent = e;
        return changed();
    }

    public LegacyStyle1152 setInsertion(String s) {
        insertion = s;
        return changed();
    }

    public LegacyStyle1152 inheritFrom(LegacyStyle1152 p) {
        parent = p;
        return changed();
    }

    public LegacyStyle1152 getParent() {
        return parent;
    }

    /** 1.15: the section-sign codes of this style ({@code §c§l}). */
    public String getLegacyFormatCodes() {
        if (isEmpty()) return parent != null ? parent.getLegacyFormatCodes() : "";
        StringBuilder sb = new StringBuilder();
        if (getColor() != null) sb.append(getColor());
        if (isBold()) sb.append(ChatFormatting.BOLD);
        if (isItalic()) sb.append(ChatFormatting.ITALIC);
        if (isUnderlined()) sb.append(ChatFormatting.UNDERLINE);
        if (isObfuscated()) sb.append(ChatFormatting.OBFUSCATED);
        if (isStrikethrough()) sb.append(ChatFormatting.STRIKETHROUGH);
        return sb.toString();
    }

    /** 1.15's shallow copy (same parent, unbound). */
    public LegacyStyle1152 copy() {
        LegacyStyle1152 s = flatCopy();
        s.parent = parent;
        return s;
    }

    /** 1.15's flat copy: the resolved values, no parent (unbound). */
    public LegacyStyle1152 flatCopy() {
        LegacyStyle1152 s = new LegacyStyle1152();
        s.base = base;
        s.color = getColor();
        s.bold = bold != null ? bold : parent != null ? parent.bold : null;
        s.italic = italic != null ? italic : parent != null ? parent.italic : null;
        s.underlined = underlined != null ? underlined : parent != null ? parent.underlined : null;
        s.strikethrough = strikethrough != null ? strikethrough : parent != null ? parent.strikethrough : null;
        s.obfuscated = obfuscated != null ? obfuscated : parent != null ? parent.obfuscated : null;
        s.clickEvent = getClickEvent();
        s.hoverEvent = getHoverEvent();
        s.insertion = getInsertion();
        return s;
    }

    public String toStringResolved() {
        return toHost().toString();
    }

    @Override
    public String toString() {
        return toHost().toString();
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof LegacyStyle1152 s && Objects.equals(toHost(), s.toHost());
    }

    @Override
    public int hashCode() {
        return toHost().hashCode();
    }
}
