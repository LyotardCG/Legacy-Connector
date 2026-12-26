package legacyconnector.vb1_7_3.net.minecraft.stat;

import legacyconnector.vb1_7_3.net.minecraft.achievement.Achievement;
import legacyconnector.vb1_7_3.net.minecraft.client.Minecraft;
import org.kylebeep.legacyconnector.vb1_7_3.AdvancementsB173;

/** Advancement queries share the same native progress that original award callbacks modify. */
public class PlayerStats {
    private final java.util.Map<Stat,Integer> stats=new java.util.HashMap<>();
    /**
     * Counts for the player whose code runs. On the server that is the native counter; Beta's client counted for itself, the modern one
     * may not write the server's numbers, so there the amount only shows in this session (leaving the game is counted by the server anyway).
     */
    public synchronized void increment(Stat stat,int amount){
        stats.merge(stat,amount,Integer::sum);
        var player=Minecraft.mcc$get$player(Minecraft.mcc$instance());
        if(player!=null&&player.mcc$modern instanceof net.minecraft.server.level.ServerPlayer nativePlayer)AdvancementsB173.increment(nativePlayer,stat,amount);
    }
    /**
     * On the server the player's real count, the game's own included. A client knows the server's numbers only while the statistics screen
     * asks for them, so there it is what this session counted.
     */
    public synchronized int get(Stat stat){
        var player=Minecraft.mcc$get$player(Minecraft.mcc$instance());
        if(stat!=null&&player!=null&&player.mcc$modern instanceof net.minecraft.server.level.ServerPlayer nativePlayer){
            if(stat instanceof Achievement achievement)return hasAchievement(achievement)?Math.max(1,stats.getOrDefault(stat,0)):0;
            return AdvancementsB173.count(nativePlayer,stat);
        }
        return stats.getOrDefault(stat,0);
    }
    public boolean hasAchievement(Achievement achievement){
        var player=Minecraft.mcc$get$player(Minecraft.mcc$instance());
        if(player!=null&&player.mcc$modern instanceof net.minecraft.server.level.ServerPlayer nativePlayer){var advancement=nativePlayer.getServer().getAdvancements().get(AdvancementsB173.idOf(achievement));return advancement!=null&&nativePlayer.getAdvancements().getOrStartProgress(advancement).isDone();}
        return org.kylebeep.legacyconnector.vb1_7_3.MenusB173.hasAchievement(AdvancementsB173.idOf(achievement));
    }
}
