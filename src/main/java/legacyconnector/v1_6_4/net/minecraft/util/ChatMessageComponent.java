package legacyconnector.v1_6_4.net.minecraft.util;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentText;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation;
import legacyconnector.v1_7_10.net.minecraft.util.ChatStyle;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import legacyconnector.v1_7_10.net.minecraft.util.IChatComponent;

/**
 * 1.6.4's chat message builder ({@code ChatMessageComponent.createFromText("x").setColor(...)}), which 1.7.10 replaced with
 * {@code IChatComponent}. The same tree as 1.6.4's: a piece is words, a translation with its arguments, or a list of pieces, so adding to words makes them
 * the first piece of a list and leaves them the style they had. It becomes the 1.7.10 shim's component on use ({@link #mcc$toLegacy}).
 */
public class ChatMessageComponent {
    private EnumChatFormatting color;
    private Boolean bold;
    private Boolean italic;
    private Boolean underline;
    private Boolean obfuscated;
    private String text;
    private String translationKey;
    /** The parts of a message without words of its own, or the arguments of a translation: 1.6.4 had one list for both. */
    private final List<ChatMessageComponent> subComponents = new ArrayList<>();
    /** Not used: the arguments are in {@link #subComponents}. Earlier builds had it, and the list of shim members names it. */
    private Object[] translationArgs;

    public ChatMessageComponent() {}

    public static ChatMessageComponent createFromText(String text) {
        ChatMessageComponent c = new ChatMessageComponent();
        c.addText(text);
        return c;
    }

    public static ChatMessageComponent createFromTranslationKey(String key) {
        ChatMessageComponent c = new ChatMessageComponent();
        c.addKey(key);
        return c;
    }

    public static ChatMessageComponent createFromTranslationWithSubstitutions(String key, Object... args) {
        ChatMessageComponent c = new ChatMessageComponent();
        c.addFormatted(key, args);
        return c;
    }

    public static ChatMessageComponent createFromJson(String json) {
        ChatMessageComponent parsed = json == null ? null : mcc$read(com.google.gson.JsonParser.parseString(json));
        return parsed == null ? createFromText("") : parsed;
    }

    /** 1.6.4's JSON: "using" for the arguments of a translation, a list under "text" for the parts. The names of later versions are read as well. */
    private static ChatMessageComponent mcc$read(com.google.gson.JsonElement json) {
        if (json == null || json.isJsonNull()) return null;
        ChatMessageComponent c = new ChatMessageComponent();
        if (!json.isJsonObject()) {
            if (json.isJsonPrimitive()) return c.addText(json.getAsString());
            for (var part : json.getAsJsonArray()) c.appendComponent(mcc$read(part));
            return c;
        }
        var o = json.getAsJsonObject();
        if (o.has("color") && o.get("color").isJsonPrimitive()) {
            EnumChatFormatting color = EnumChatFormatting.getValueByName(o.get("color").getAsString());
            if (color == null || !color.isColor()) throw new com.google.gson.JsonParseException("Given color (" + o.get("color").getAsString() + ") is not a valid selection");
            c.color = color;
        }
        c.bold = mcc$flag(o, "bold");
        c.italic = mcc$flag(o, "italic");
        c.underline = mcc$flag(o, "underlined");
        c.obfuscated = mcc$flag(o, "obfuscated");
        var text = o.get("text");
        var key = o.get("translate");
        if (text != null) {
            if (text.isJsonPrimitive()) c.addText(text.getAsString());
            else if (text.isJsonArray()) for (var part : text.getAsJsonArray()) mcc$add(c.subComponents, part);
        } else if (key != null && key.isJsonPrimitive()) {
            c.translationKey = key.getAsString();
            var using = o.has("using") ? o.get("using") : o.get("with");
            if (using != null && using.isJsonPrimitive()) c.subComponents.add(createFromText(using.getAsString()));
            else if (using != null && using.isJsonArray()) for (var arg : using.getAsJsonArray()) mcc$add(c.subComponents, arg);
        }
        if (o.get("extra") instanceof com.google.gson.JsonArray extra) for (var part : extra) c.appendComponent(mcc$read(part));
        return c;
    }

    private static void mcc$add(List<ChatMessageComponent> to, com.google.gson.JsonElement json) {
        ChatMessageComponent part = mcc$read(json);
        if (part != null) to.add(part);
    }

    private static Boolean mcc$flag(com.google.gson.JsonObject o, String name) {
        return o.has(name) && o.get(name).isJsonPrimitive() ? (Boolean) o.get(name).getAsBoolean() : null;
    }

    private com.google.gson.JsonElement mcc$json() {
        var o = new com.google.gson.JsonObject();
        if (color != null) o.addProperty("color", color.getFriendlyName());
        if (bold != null) o.addProperty("bold", bold);
        if (italic != null) o.addProperty("italic", italic);
        if (underline != null) o.addProperty("underlined", underline);
        if (obfuscated != null) o.addProperty("obfuscated", obfuscated);
        if (text != null) o.addProperty("text", text);
        else if (translationKey != null) o.addProperty("translate", translationKey);
        if (text == null && !subComponents.isEmpty()) {
            var parts = new com.google.gson.JsonArray();
            // 1.6.4 wrote a part of words as the bare words and so lost its style; here it stays an object when it has one
            for (ChatMessageComponent part : subComponents) parts.add(part.text != null && part.mcc$plain() ? new com.google.gson.JsonPrimitive(part.text) : part.mcc$json());
            o.add(translationKey == null ? "text" : "using", parts);
        }
        return o;
    }

    private boolean mcc$plain() {
        return color == null && bold == null && italic == null && underline == null && obfuscated == null;
    }

    /** A message of the 1.7.10 shim as 1.6.4's, without what 1.6.4 had not (what a click does, a tooltip, struck out text). */
    public static ChatMessageComponent mcc$of(IChatComponent message) {
        ChatMessageComponent own = new ChatMessageComponent();
        if (message instanceof ChatComponentTranslation line) {
            own.translationKey = line.getKey();
            for (Object arg : line.getFormatArgs()) own.subComponents.add(arg instanceof IChatComponent c ? mcc$of(c) : createFromText(String.valueOf(arg)));
        } else {
            own.text = String.valueOf(message.getUnformattedTextForChat());
        }
        ChatMessageComponent c = own;
        if (!message.getSiblings().isEmpty()) { // which also inherit the style of the words before them
            c = new ChatMessageComponent();
            if (own.text == null || !own.text.isEmpty()) c.subComponents.add(own);
            for (Object sibling : message.getSiblings()) c.subComponents.add(mcc$of((IChatComponent) sibling));
        }
        ChatStyle style = message.getChatStyle();
        c.color = style.createShallowCopy().setParentStyle(null).getColor();
        if (c.color != null && !c.color.isColor()) c.color = null; // 1.6.4 took no other
        c.bold = style.mcc$said(EnumChatFormatting.BOLD);
        c.italic = style.mcc$said(EnumChatFormatting.ITALIC);
        c.underline = style.mcc$said(EnumChatFormatting.UNDERLINE);
        c.obfuscated = style.mcc$said(EnumChatFormatting.OBFUSCATED);
        return c;
    }

    public ChatMessageComponent setColor(EnumChatFormatting color) {
        if (color != null && !color.isColor()) throw new IllegalArgumentException("Argument is not a valid color!");
        this.color = color;
        return this;
    }

    public EnumChatFormatting getColor() {
        return color;
    }

    public ChatMessageComponent setBold(Boolean bold) {
        this.bold = bold;
        return this;
    }

    public Boolean isBold() {
        return bold;
    }

    public ChatMessageComponent setItalic(Boolean italic) {
        this.italic = italic;
        return this;
    }

    public Boolean isItalic() {
        return italic;
    }

    public ChatMessageComponent setUnderline(Boolean underline) {
        this.underline = underline;
        return this;
    }

    public Boolean isUnderline() {
        return underline;
    }

    public ChatMessageComponent setObfuscated(Boolean obfuscated) {
        this.obfuscated = obfuscated;
        return this;
    }

    public Boolean isObfuscated() {
        return obfuscated;
    }

    /** Plain text, or the text of the root when it has no translation key. */
    public String getText() {
        return text;
    }

    public String getTranslationKey() {
        return translationKey;
    }

    public List getSubComponents() {
        return subComponents;
    }

    /** Adds words: the first ones of an empty message are its own. */
    public ChatMessageComponent addText(String text) {
        if (mcc$isList()) this.text = text;
        else appendComponent(createFromText(text));
        return this;
    }

    public ChatMessageComponent addKey(String key) {
        if (mcc$isList()) this.translationKey = key;
        else appendComponent(createFromTranslationKey(key));
        return this;
    }

    public ChatMessageComponent addFormatted(String key, Object... args) {
        if (!mcc$isList()) return appendComponent(createFromTranslationWithSubstitutions(key, args));
        translationKey = key;
        for (Object arg : args) subComponents.add(arg instanceof ChatMessageComponent c ? c : createFromText(String.valueOf(arg)));
        return this;
    }

    public ChatMessageComponent appendComponent(ChatMessageComponent component) {
        if (component == null) return this; // 1.6.4 failed when the message was shown
        if (text != null || translationKey != null) {
            // the words so far become the first piece and keep the style they have now
            ChatMessageComponent first = new ChatMessageComponent();
            first.color = color;
            first.bold = bold;
            first.italic = italic;
            first.underline = underline;
            first.obfuscated = obfuscated;
            first.text = text;
            first.translationKey = translationKey;
            first.subComponents.addAll(subComponents);
            text = null;
            translationKey = null;
            subComponents.clear();
            subComponents.add(first);
        }
        subComponents.add(component);
        return this;
    }

    /** Whether words may still become the message's own (1.6.4: neither words nor parts yet). */
    private boolean mcc$isList() {
        return text == null && translationKey == null && subComponents.isEmpty();
    }

    @Override
    public String toString() {
        return toStringWithFormatting(false);
    }

    public String toStringWithFormatting(boolean withFormatting) {
        return mcc$write(withFormatting, null, false, false, false, false);
    }

    private String mcc$write(boolean codes, EnumChatFormatting color, boolean bold, boolean italic, boolean underline, boolean obfuscated) {
        if (this.color != null) color = this.color;
        if (this.bold != null) bold = this.bold;
        if (this.italic != null) italic = this.italic;
        if (this.underline != null) underline = this.underline;
        if (this.obfuscated != null) obfuscated = this.obfuscated;
        StringBuilder mine = new StringBuilder();
        if (codes) {
            if (color != null) mine.append(color);
            else if (bold || italic || underline || obfuscated) mine.append(EnumChatFormatting.RESET);
            if (bold) mine.append(EnumChatFormatting.BOLD);
            if (italic) mine.append(EnumChatFormatting.ITALIC);
            if (underline) mine.append(EnumChatFormatting.UNDERLINE);
            if (obfuscated) mine.append(EnumChatFormatting.OBFUSCATED);
        }
        if (text != null && translationKey == null) return mine + text;
        String[] parts = new String[subComponents.size()];
        for (int i = 0; i < parts.length; i++) parts[i] = subComponents.get(i).mcc$write(codes, color, bold, italic, underline, obfuscated);
        if (translationKey != null) {
            return mine + (parts.length == 0 ? legacyconnector.v1_7_10.net.minecraft.util.StatCollector.translateToLocal(translationKey)
                    : legacyconnector.v1_7_10.net.minecraft.util.StatCollector.translateToLocalFormatted(translationKey, (Object[]) parts));
        }
        StringBuilder out = new StringBuilder();
        for (String part : parts) out.append(mine).append(part);
        return out.toString();
    }

    /**
     * A message as 1.6.4 wrote it with formatting: a piece's codes stand before it, a reset before decorations without a colour, nothing behind it
     * (1.7.10 closes every piece with a reset). {@code apart}: a plain piece behind a formatted one gets a reset too, for a message that was not made of 1.6.4's.
     */
    public static String mcc$codes(IChatComponent message, boolean apart) {
        StringBuilder out = new StringBuilder();
        boolean open = false;
        for (IChatComponent piece : message) {
            if (piece.getUnformattedTextForChat().isEmpty()) continue; // a list of pieces, which wrote nothing of its own
            String codes = piece.getChatStyle().getFormattingCode();
            if (codes.isEmpty() ? apart && open : piece.getChatStyle().getColor() == null) out.append(EnumChatFormatting.RESET);
            open = !codes.isEmpty();
            out.append(codes).append(piece.getUnformattedTextForChat());
        }
        return out.toString();
    }

    public String toJson() {
        return mcc$json().toString();
    }

    /** The same message as the 1.7.10 shim's component. */
    public IChatComponent mcc$toLegacy() {
        IChatComponent root;
        if (translationKey != null) {
            Object[] args = new Object[subComponents.size()];
            for (int i = 0; i < args.length; i++) {
                ChatMessageComponent arg = subComponents.get(i);
                args[i] = arg.text != null && arg.mcc$plain() ? arg.text : arg.mcc$toLegacy();
            }
            root = new ChatComponentTranslation(translationKey, args);
        } else {
            root = new ChatComponentText(text == null ? "" : text);
        }
        if (color != null || bold != null || italic != null || underline != null || obfuscated != null) {
            ChatStyle style = new ChatStyle();
            if (color != null) style.setColor(color);
            if (bold != null) style.setBold(bold);
            if (italic != null) style.setItalic(italic);
            if (underline != null) style.setUnderlined(underline);
            if (obfuscated != null) style.setObfuscated(obfuscated);
            root.setChatStyle(style);
        }
        if (translationKey == null) for (ChatMessageComponent sub : subComponents) root.appendSibling(sub.mcc$toLegacy());
        return root;
    }
}
