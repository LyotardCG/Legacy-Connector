package legacyconnector.v1_7_10.net.minecraft.event;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentText;
import legacyconnector.v1_7_10.net.minecraft.util.IChatComponent;
import net.minecraft.network.chat.Component;

/**
 * What hovering a chat component shows: a text, an item (its NBT as text) or an achievement (its id), which the modern game has no tooltip for: it gets
 * the text 1.7.10 drew.
 */
public class HoverEvent {
    public enum Action {
        SHOW_TEXT("show_text", true),
        SHOW_ACHIEVEMENT("show_achievement", true),
        SHOW_ITEM("show_item", true);

        /** 1.7.10's name -> action table; mods read it by reflection and add the actions they create with EnumHelper (LOTR's chat events). */
        private static final java.util.Map nameMapping = new java.util.HashMap();

        static {
            for (Action a : values()) nameMapping.put(a.name, a);
        }

        private final String name;
        private final boolean allowedInChat;

        Action(String name, boolean allowedInChat) {
            this.name = name;
            this.allowedInChat = allowedInChat;
        }

        public boolean shouldAllowInChat() {
            return allowedInChat;
        }

        public String getCanonicalName() {
            return name;
        }

        public static Action getValueByCanonicalName(String name) {
            return (Action) nameMapping.get(name);
        }
    }

    private final Action action;
    private final IChatComponent value;

    public HoverEvent(Action action, IChatComponent value) {
        this.action = action;
        this.value = value;
    }

    public Action getAction() {
        return action;
    }

    public IChatComponent getValue() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other != null && getClass() == other.getClass() && action == ((HoverEvent) other).action && java.util.Objects.equals(value, ((HoverEvent) other).value);
    }

    @Override
    public String toString() {
        return "HoverEvent{action=" + action + ", value='" + value + "'}";
    }

    @Override
    public int hashCode() {
        return 31 * action.hashCode() + (value == null ? 0 : value.hashCode());
    }

    /** The modern tooltip an item's was read from: its text cannot say all the modern stack has. */
    private net.minecraft.network.chat.HoverEvent mcc$from;

    /** A modern tooltip; null for one 1.7.10 had no kind of (an entity). */
    public static HoverEvent mcc$of(net.minecraft.network.chat.HoverEvent modern) {
        var text = modern.getValue(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT);
        if (text != null) return new HoverEvent(Action.SHOW_TEXT, IChatComponent.mcc$fromModern(text));
        var item = modern.getValue(net.minecraft.network.chat.HoverEvent.Action.SHOW_ITEM);
        if (item == null) return null;
        try {
            var tag = ItemStack.mcc$wrap(item.getItemStack()).writeToNBT(new legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound());
            HoverEvent out = new HoverEvent(Action.SHOW_ITEM, new ChatComponentText(tag.toString()));
            out.mcc$from = modern;
            return out;
        } catch (RuntimeException | LinkageError e) {
            return null; // an item 1.7.10's format cannot name
        }
    }

    public net.minecraft.network.chat.HoverEvent mcc$modern() {
        if (mcc$from != null) return mcc$from;
        if (value == null) return null;
        if (action == Action.SHOW_TEXT) return mcc$text(value.mcc$toModern());
        if (action == Action.SHOW_ITEM) {
            ItemStack stack = null;
            try {
                if (legacyconnector.v1_7_10.net.minecraft.nbt.JsonToNBT.func_150315_a(value.getUnformattedText()) instanceof legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
                    stack = ItemStack.loadItemStackFromNBT(tag);
                }
            } catch (Exception e) {
                // told below, as in 1.7.10
            }
            var modern = stack == null ? net.minecraft.world.item.ItemStack.EMPTY : stack.mcc$modern();
            if (modern.isEmpty()) return mcc$text(Component.literal("Invalid Item!").withStyle(net.minecraft.ChatFormatting.RED));
            return new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_ITEM,
                    new net.minecraft.network.chat.HoverEvent.ItemStackInfo(modern.copy()));
        }
        if (action == Action.SHOW_ACHIEVEMENT) {
            var stat = legacyconnector.v1_7_10.net.minecraft.stats.StatList.getOneShotStat(value.getUnformattedText());
            if (stat == null) return mcc$text(Component.literal("Invalid statistic/achievement!").withStyle(net.minecraft.ChatFormatting.RED));
            IChatComponent name = stat.getStatName().createCopy();
            name.getChatStyle().setChatHoverEvent(null); // the name has this same tooltip
            var shown = Component.empty().append(name.mcc$toModern()).append("\n").append((stat.isAchievement()
                    ? Component.translatableWithFallback("stats.tooltip.type.achievement", "Achievement")
                    : Component.translatableWithFallback("stats.tooltip.type.statistic", "Statistic")).withStyle(net.minecraft.ChatFormatting.ITALIC));
            if (stat instanceof legacyconnector.v1_7_10.net.minecraft.stats.Achievement a) shown.append("\n").append(a.mcc$description());
            return mcc$text(shown);
        }
        return null; // one a mod added
    }

    private static net.minecraft.network.chat.HoverEvent mcc$text(Component text) {
        return new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, text);
    }
}
