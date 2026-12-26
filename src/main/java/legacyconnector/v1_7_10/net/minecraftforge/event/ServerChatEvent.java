package legacyconnector.v1_7_10.net.minecraftforge.event;

import legacyconnector.v1_6_4.net.minecraft.util.ChatMessageComponent;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Cancelable;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation;
import legacyconnector.v1_7_10.net.minecraft.util.IChatComponent;

/** A chat message a player sent to the server. */
@Cancelable
public class ServerChatEvent extends Event {
    public final String message;
    public final String username;
    public final EntityPlayerMP player;
    public ChatComponentTranslation component;
    /** The line a 1.4.7 or 1.5 mod wrote ({@link #mcc$line(String)}), else null. */
    public String line;

    /** The component as {@link #line} or the game made it: while it is the same, that is the line. */
    private IChatComponent mcc$lineOf;

    /** The object 1.6.4 mods were given of the component: they change it in place, as it was the one broadcast. */
    private ChatMessageComponent mcc$older;
    private IChatComponent mcc$olderWas;
    private ChatComponentTranslation mcc$olderOf;

    public ServerChatEvent(EntityPlayerMP player, String message, ChatComponentTranslation component) {
        this.message = message;
        this.player = player;
        this.username = player == null ? "" : player.getCommandSenderName();
        this.component = component;
        if (component != null && component.getKey().equals("chat.type.text")) mcc$lineOf = component.createCopy();
    }

    /** The line as those versions rewrote it: from now on the line of the other versions' mods too; null drops it. */
    public void mcc$line(String text) {
        line = text;
        component = text == null ? null : new ChatComponentTranslation("%s", text);
        mcc$lineOf = component == null ? null : component.createCopy();
    }

    /** The line as 1.4.7 and 1.5 had it, what mods of other versions made of it included; {@code team}: the name with its team's colours, as 1.5 wrote it. */
    public String mcc$line(boolean team) {
        mcc$settle();
        if (component == null) return null;
        if (!component.equals(mcc$lineOf)) return ChatMessageComponent.mcc$codes(component, true);
        if (line != null) return line;
        String name = team && player != null ? legacyconnector.v1_7_10.net.minecraft.scoreboard.ScorePlayerTeam.formatPlayerName(player.getTeam(), username) : username;
        return "<" + name + "> " + message;
    }

    /** The component as 1.6.4's, the same object as long as no other mod sets another line. */
    public ChatMessageComponent mcc$older() {
        mcc$settle();
        if (component == null) return null;
        if (mcc$olderOf != component) mcc$handOut(ChatMessageComponent.mcc$of(component));
        return mcc$older;
    }

    public void mcc$older(ChatMessageComponent whole) {
        component = whole == null ? null : mcc$whole(whole.mcc$toLegacy());
        if (whole != null) mcc$handOut(whole);
    }

    private void mcc$handOut(ChatMessageComponent whole) {
        mcc$older = whole;
        mcc$olderWas = whole.mcc$toLegacy();
        mcc$olderOf = component;
    }

    private static ChatComponentTranslation mcc$whole(IChatComponent line) {
        return line instanceof ChatComponentTranslation t ? t : new ChatComponentTranslation("%s", line);
    }

    /** What 1.6.4 mods changed in their object goes into the component. */
    private void mcc$settle() {
        if (mcc$older == null || mcc$olderOf != component) return;
        IChatComponent now = mcc$older.mcc$toLegacy();
        if (now.equals(mcc$olderWas)) return;
        component = mcc$whole(now);
        mcc$handOut(mcc$older);
    }

    /** The bus asks this before each handler and at the end: so the next one, of whatever version, finds what the one before it changed. */
    @Override
    public boolean isCanceled() {
        mcc$settle();
        return super.isCanceled();
    }
}
