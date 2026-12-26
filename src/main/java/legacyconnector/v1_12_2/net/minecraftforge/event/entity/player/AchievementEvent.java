package legacyconnector.v1_12_2.net.minecraftforge.event.entity.player;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.stats.Achievement;

/** 1.8 to 1.11.2 (1.12 has advancements): a player is about to earn an achievement; cancel it to withhold it. */
@legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Cancelable
public class AchievementEvent extends PlayerEvent {
    /** 1.8.9 mods read the field, later ones {@link #getAchievement}. */
    public final Achievement achievement;

    public AchievementEvent(EntityPlayer player, Achievement achievement) {
        super(player);
        this.achievement = achievement;
    }

    public Achievement getAchievement() {
        return achievement;
    }
}
