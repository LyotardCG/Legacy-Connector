package legacyconnector.vb1_7_3.net.minecraft.client.gui.hud;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import legacyconnector.vb1_7_3.net.minecraft.client.resource.language.TranslationStorage;
import org.kylebeep.legacyconnector.vb1_7_3.HudOverlayB173;

/** Beta 1.7.3 {@code GuiIngame}, a {@code Gui} (mods draw with its fills and gradients); original chat calls target the player participating in the current legacy callback. */
public class InGameHud extends legacyconnector.vb1_7_3.net.minecraft.client.gui.DrawContext {
    private static final int MAX_LINES=50;
    /** Beta's chat was 320 pixels wide. */
    private static final int LINE_WIDTH=320;
    /**
     * The client's chat, newest line first. Mods read Beta's private list by reflection (a map mod looks for its server's greeting there), so
     * it is one list for every instance, filled from what the native chat shows ({@link #mcc$received}); what a mod adds or removes in it does
     * not reach the native chat. Copy on write: a mod may walk it while a message arrives.
     */
    private static final List<ChatHudLine> LINES=new CopyOnWriteArrayList<>();
    private List<ChatHudLine> messages=LINES;

    public void setRecordPlayingOverlay(String name){HudOverlayB173.record(name);}
    public void addChatMessage(String message){var player=legacyconnector.vb1_7_3.net.minecraft.client.Minecraft.mcc$get$player(legacyconnector.vb1_7_3.net.minecraft.client.Minecraft.mcc$instance());if(player!=null)player.sendMessage(message);}
    /** Beta's {@code addChatMessageTranslate}: the text the key stands for. */
    public void addTranslatedChatMessage(String key){addChatMessage(TranslationStorage.getInstance().get(key));}
    /** Beta's {@code clearChatMessages}: empties the chat of the player this callback runs for. */
    public void clearChat(){HudOverlayB173.clearChat();}

    /** A line the client's chat shows, cut into pieces of at most 320 pixels as Beta cut it. */
    public static void mcc$received(String text,java.util.function.ToIntFunction<String> width){
        String rest=text;
        while(width.applyAsInt(rest)>LINE_WIDTH){
            int end=1;
            while(end<rest.length()&&width.applyAsInt(rest.substring(0,end+1))<=LINE_WIDTH)end++;
            if(end>=rest.length())break;
            add(rest.substring(0,end));rest=rest.substring(end);
        }
        add(rest);
    }
    private static void add(String line){
        LINES.add(0,new ChatHudLine(line));
        while(LINES.size()>MAX_LINES)LINES.remove(LINES.size()-1);
    }
    /** One client tick: the lines get older. */
    public static void mcc$tick(){for(var line:LINES)line.age++;}
    public static void mcc$cleared(){LINES.clear();}
    public static List<ChatHudLine> mcc$lines(){return List.copyOf(LINES);}
}
