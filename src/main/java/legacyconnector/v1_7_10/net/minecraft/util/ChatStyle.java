package legacyconnector.v1_7_10.net.minecraft.util;

import net.minecraft.network.chat.Style;

/** 1.7.10's text style: colour, formats, what a click does and what the pointer shows; unset values come from the parent style. */
public class ChatStyle {
    private EnumChatFormatting color;
    private Boolean bold;
    private Boolean italic;
    private Boolean underlined;
    private Boolean strikethrough;
    private Boolean obfuscated;
    private legacyconnector.v1_7_10.net.minecraft.event.ClickEvent clickEvent;
    private legacyconnector.v1_7_10.net.minecraft.event.HoverEvent hoverEvent;

    private ChatStyle parentStyle;

    /** The modern style this one was read from, for what the fields above cannot say (an RGB colour, an item's tooltip, a font); a setter takes its part out. */
    private Style rest;

    /** A modern style as 1.7.10's; turned back ({@link #mcc$modern}) nothing of it is lost but what a mod has set anew. */
    public static ChatStyle mcc$of(Style modern) {
        ChatStyle s = new ChatStyle();
        if (modern == null || modern.isEmpty()) return s;
        s.rest = modern;
        if (modern.getColor() != null) s.color = EnumChatFormatting.getValueByName(modern.getColor().serialize());
        // a Style answers "unset" and "off" alike: laid over one that has it on, only "off" shows
        Style on = modern.applyTo(Style.EMPTY.withBold(true).withItalic(true).withUnderlined(true).withStrikethrough(true).withObfuscated(true));
        s.bold = modern.isBold() ? Boolean.TRUE : on.isBold() ? null : Boolean.FALSE;
        s.italic = modern.isItalic() ? Boolean.TRUE : on.isItalic() ? null : Boolean.FALSE;
        s.underlined = modern.isUnderlined() ? Boolean.TRUE : on.isUnderlined() ? null : Boolean.FALSE;
        s.strikethrough = modern.isStrikethrough() ? Boolean.TRUE : on.isStrikethrough() ? null : Boolean.FALSE;
        s.obfuscated = modern.isObfuscated() ? Boolean.TRUE : on.isObfuscated() ? null : Boolean.FALSE;
        var click = modern.getClickEvent();
        if (click != null) {
            var action = legacyconnector.v1_7_10.net.minecraft.event.ClickEvent.Action.getValueByCanonicalName(click.getAction().getSerializedName());
            if (action != null) s.clickEvent = new legacyconnector.v1_7_10.net.minecraft.event.ClickEvent(action, click.getValue());
        }
        var hover = modern.getHoverEvent();
        if (hover != null) s.hoverEvent = legacyconnector.v1_7_10.net.minecraft.event.HoverEvent.mcc$of(hover);
        return s;
    }

    /** The style this one inherits unset attributes from (a component's style inherits from its parent component's). */
    public ChatStyle setParentStyle(ChatStyle parent) {
        this.parentStyle = parent == this ? null : parent;
        return this;
    }

    public legacyconnector.v1_7_10.net.minecraft.event.ClickEvent getChatClickEvent() {
        return clickEvent != null ? clickEvent : parentStyle == null ? null : parentStyle.getChatClickEvent();
    }

    public ChatStyle setChatClickEvent(legacyconnector.v1_7_10.net.minecraft.event.ClickEvent event) {
        clickEvent = event;
        if (rest != null) rest = rest.withClickEvent(null);
        return this;
    }

    public legacyconnector.v1_7_10.net.minecraft.event.HoverEvent getChatHoverEvent() {
        return hoverEvent != null ? hoverEvent : parentStyle == null ? null : parentStyle.getChatHoverEvent();
    }

    public ChatStyle setChatHoverEvent(legacyconnector.v1_7_10.net.minecraft.event.HoverEvent event) {
        hoverEvent = event;
        if (rest != null) rest = rest.withHoverEvent(null);
        return this;
    }

    public EnumChatFormatting getColor() {
        return color != null ? color : parentStyle == null ? null : parentStyle.getColor();
    }

    /** The formatting codes of this style as section-sign text ("&sect;l&sect;o" ...), colour first. */
    public String getFormattingCode() {
        StringBuilder out = new StringBuilder();
        EnumChatFormatting c = getColor();
        if (c != null) out.append(c);
        if (getBold()) out.append(EnumChatFormatting.BOLD);
        if (getItalic()) out.append(EnumChatFormatting.ITALIC);
        if (getUnderlined()) out.append(EnumChatFormatting.UNDERLINE);
        if (getObfuscated()) out.append(EnumChatFormatting.OBFUSCATED);
        if (getStrikethrough()) out.append(EnumChatFormatting.STRIKETHROUGH);
        return out.toString();
    }

    public boolean getBold() {
        return bold != null ? bold : parentStyle != null && parentStyle.getBold();
    }

    public boolean getItalic() {
        return italic != null ? italic : parentStyle != null && parentStyle.getItalic();
    }

    public boolean getUnderlined() {
        return underlined != null ? underlined : parentStyle != null && parentStyle.getUnderlined();
    }

    public boolean getStrikethrough() {
        return strikethrough != null ? strikethrough : parentStyle != null && parentStyle.getStrikethrough();
    }

    public boolean getObfuscated() {
        return obfuscated != null ? obfuscated : parentStyle != null && parentStyle.getObfuscated();
    }

    public ChatStyle setColor(EnumChatFormatting color) {
        this.color = color;
        if (rest != null) rest = rest.withColor((net.minecraft.network.chat.TextColor) null);
        return this;
    }

    public ChatStyle setBold(Boolean v) {
        bold = v;
        if (rest != null) rest = rest.withBold(null);
        return this;
    }

    public ChatStyle setItalic(Boolean v) {
        italic = v;
        if (rest != null) rest = rest.withItalic(null);
        return this;
    }

    public ChatStyle setUnderlined(Boolean v) {
        underlined = v;
        if (rest != null) rest = rest.withUnderlined(null);
        return this;
    }

    public ChatStyle setStrikethrough(Boolean v) {
        strikethrough = v;
        if (rest != null) rest = rest.withStrikethrough(null);
        return this;
    }

    public ChatStyle setObfuscated(Boolean v) {
        obfuscated = v;
        if (rest != null) rest = rest.withObfuscated(null);
        return this;
    }

    public ChatStyle createShallowCopy() {
        ChatStyle s = new ChatStyle();
        s.color = color;
        s.bold = bold;
        s.italic = italic;
        s.underlined = underlined;
        s.strikethrough = strikethrough;
        s.obfuscated = obfuscated;
        s.clickEvent = clickEvent;
        s.hoverEvent = hoverEvent;
        s.parentStyle = parentStyle;
        s.rest = rest;
        return s;
    }

    public ChatStyle createDeepCopy() {
        // nothing left to inherit: every value as it is now, those of the parents too
        ChatStyle s = new ChatStyle();
        s.bold = getBold();
        s.italic = getItalic();
        s.strikethrough = getStrikethrough();
        s.underlined = getUnderlined();
        s.obfuscated = getObfuscated();
        s.color = getColor();
        s.clickEvent = getChatClickEvent();
        s.hoverEvent = getChatHoverEvent();
        s.rest = mcc$modern();
        return s;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ChatStyle that && getBold() == that.getBold() && getColor() == that.getColor() && getItalic() == that.getItalic()
                && getObfuscated() == that.getObfuscated() && getStrikethrough() == that.getStrikethrough() && getUnderlined() == that.getUnderlined()
                && java.util.Objects.equals(getChatClickEvent(), that.getChatClickEvent()) && java.util.Objects.equals(getChatHoverEvent(), that.getChatHoverEvent());
    }

    /** Over the values {@link #equals} compares: 1.7.10 took the fields and failed for every style with an unset one. */
    @Override
    public int hashCode() {
        return java.util.Objects.hash(getColor(), getBold(), getItalic(), getUnderlined(), getStrikethrough(), getObfuscated(), getChatClickEvent(), getChatHoverEvent());
    }

    @Override
    public String toString() {
        return "Style{hasParent=" + (parentStyle != null) + ", color=" + color + ", bold=" + bold + ", italic=" + italic + ", underlined=" + underlined
                + ", obfuscated=" + obfuscated + ", clickEvent=" + getChatClickEvent() + ", hoverEvent=" + getChatHoverEvent() + '}';
    }

    /** Whether nothing is set (the style inherits everything). */
    public boolean isEmpty() {
        return bold == null && italic == null && strikethrough == null && underlined == null && obfuscated == null && color == null
                && clickEvent == null && hoverEvent == null;
    }

    /** The Gson adapter for styles in the 1.7.10 JSON layout (colours by lower-case name, click and hover events as objects). */
    public static class Serializer implements com.google.gson.JsonDeserializer<ChatStyle>, com.google.gson.JsonSerializer<ChatStyle> {
        @Override
        public ChatStyle deserialize(com.google.gson.JsonElement json, java.lang.reflect.Type type, com.google.gson.JsonDeserializationContext context) {
            if (!json.isJsonObject()) return null;
            com.google.gson.JsonObject o = json.getAsJsonObject();
            ChatStyle s = new ChatStyle();
            if (o.has("bold")) s.bold = o.get("bold").getAsBoolean();
            if (o.has("italic")) s.italic = o.get("italic").getAsBoolean();
            if (o.has("underlined")) s.underlined = o.get("underlined").getAsBoolean();
            if (o.has("strikethrough")) s.strikethrough = o.get("strikethrough").getAsBoolean();
            if (o.has("obfuscated")) s.obfuscated = o.get("obfuscated").getAsBoolean();
            if (o.has("color")) {
                com.google.gson.JsonElement c = o.get("color");
                s.color = c.isJsonPrimitive() ? EnumChatFormatting.getValueByName(c.getAsString()) : null;
            }
            if (o.has("clickEvent") && o.get("clickEvent").isJsonObject()) {
                com.google.gson.JsonObject c = o.getAsJsonObject("clickEvent");
                var action = c.has("action") ? legacyconnector.v1_7_10.net.minecraft.event.ClickEvent.Action.getValueByCanonicalName(c.get("action").getAsString()) : null;
                String value = c.has("value") ? c.get("value").getAsString() : null;
                if (action != null && value != null && action.shouldAllowInChat()) s.clickEvent = new legacyconnector.v1_7_10.net.minecraft.event.ClickEvent(action, value);
            }
            if (o.has("hoverEvent") && o.get("hoverEvent").isJsonObject()) {
                com.google.gson.JsonObject h = o.getAsJsonObject("hoverEvent");
                var action = h.has("action") ? legacyconnector.v1_7_10.net.minecraft.event.HoverEvent.Action.getValueByCanonicalName(h.get("action").getAsString()) : null;
                IChatComponent value = h.has("value") ? context.deserialize(h.get("value"), IChatComponent.class) : null;
                if (action != null && value != null && action.shouldAllowInChat()) s.hoverEvent = new legacyconnector.v1_7_10.net.minecraft.event.HoverEvent(action, value);
            }
            return s;
        }

        @Override
        public com.google.gson.JsonElement serialize(ChatStyle s, java.lang.reflect.Type type, com.google.gson.JsonSerializationContext context) {
            if (s.isEmpty()) return null;
            com.google.gson.JsonObject o = new com.google.gson.JsonObject();
            if (s.bold != null) o.addProperty("bold", s.bold);
            if (s.italic != null) o.addProperty("italic", s.italic);
            if (s.underlined != null) o.addProperty("underlined", s.underlined);
            if (s.strikethrough != null) o.addProperty("strikethrough", s.strikethrough);
            if (s.obfuscated != null) o.addProperty("obfuscated", s.obfuscated);
            if (s.color != null) o.addProperty("color", s.color.getFriendlyName());
            if (s.clickEvent != null) {
                com.google.gson.JsonObject c = new com.google.gson.JsonObject();
                c.addProperty("action", s.clickEvent.getAction().getCanonicalName());
                c.addProperty("value", s.clickEvent.getValue());
                o.add("clickEvent", c);
            }
            if (s.hoverEvent != null) {
                com.google.gson.JsonObject h = new com.google.gson.JsonObject();
                h.addProperty("action", s.hoverEvent.getAction().getCanonicalName());
                h.add("value", context.serialize(s.hoverEvent.getValue(), IChatComponent.class));
                o.add("hoverEvent", h);
            }
            return o;
        }
    }

    /** With all it inherits: what a line printed on the client shows. */
    public Style mcc$modern() {
        return mcc$over(parentStyle == null ? Style.EMPTY : parentStyle.mcc$modern());
    }

    /**
     * What this style says itself, as 1.7.10 wrote it into a packet: a text inside another inherits there again, and a style that has served in another
     * message brings nothing of it along. A click only the client's own lines may have (a file) is left out, 1.7.10's reader dropped it too.
     */
    Style mcc$ownModern() {
        Style s = mcc$over(Style.EMPTY);
        return s.getClickEvent() == null || s.getClickEvent().getAction().isAllowedFromServer() ? s : s.withClickEvent(null);
    }

    /** Whether a text of this style may look other than plain. Styles two messages share can be each other's parents: looked up a limited number of steps. */
    boolean mcc$shows() {
        ChatStyle s = this;
        for (int i = 0; s != null && i < 64; i++, s = s.parentStyle) {
            if (s.color != null || Boolean.TRUE.equals(s.bold) || Boolean.TRUE.equals(s.italic) || Boolean.TRUE.equals(s.underlined)
                    || Boolean.TRUE.equals(s.strikethrough) || Boolean.TRUE.equals(s.obfuscated) || s.rest != null && s.rest.getColor() != null) return true;
        }
        return false;
    }

    /** A format as this style itself says it: null when it leaves it to its parent. */
    public Boolean mcc$said(EnumChatFormatting format) {
        return switch (format) {
            case BOLD -> bold;
            case ITALIC -> italic;
            case UNDERLINE -> underlined;
            case STRIKETHROUGH -> strikethrough;
            case OBFUSCATED -> obfuscated;
            default -> null;
        };
    }

    private Style mcc$over(Style s) {
        if (rest != null) s = rest.applyTo(s);
        if (color != null) {
            // whatever was given as the colour was written as a code in front of the text, in place of the parent's: a reset or a format leaves it white
            s = s.withColor(color.isColor() ? color.mcc$modern() : net.minecraft.ChatFormatting.WHITE);
            if (color.isFancyStyling()) s = s.applyFormat(color.mcc$modern());
        }
        if (bold != null) s = s.withBold(bold);
        if (italic != null) s = s.withItalic(italic);
        if (underlined != null) s = s.withUnderlined(underlined);
        if (strikethrough != null) s = s.withStrikethrough(strikethrough);
        if (obfuscated != null) s = s.withObfuscated(obfuscated);
        if (clickEvent != null && clickEvent.mcc$modern() != null) s = s.withClickEvent(clickEvent.mcc$modern());
        if (hoverEvent != null && hoverEvent.mcc$modern() != null) s = s.withHoverEvent(hoverEvent.mcc$modern());
        return s;
    }
}
