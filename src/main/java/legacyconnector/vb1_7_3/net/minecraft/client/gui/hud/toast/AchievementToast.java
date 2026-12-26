package legacyconnector.vb1_7_3.net.minecraft.client.gui.hud.toast;

import legacyconnector.vb1_7_3.net.minecraft.achievement.Achievement;
import legacyconnector.vb1_7_3.net.minecraft.client.Minecraft;
import org.kylebeep.legacyconnector.vb1_7_3.HudOverlayB173;

/**
 * Beta 1.7.3 {@code GuiAchievement}: the box in the corner that announces an achievement or, as a hint, says how to get one. Shown as a
 * native toast on the screen of the player this callback runs for.
 */
public class AchievementToast extends legacyconnector.vb1_7_3.net.minecraft.client.gui.DrawContext {
    public AchievementToast(Minecraft client) {}

    /** The achievement was got: Beta showed its name for three seconds. */
    public void set(Achievement achievement) {
        HudOverlayB173.achievement(achievement, false);
    }

    /** The hint with the achievement's description. It stays as long as it is set again each tick, then slides out. */
    public void setTutorial(Achievement achievement) {
        HudOverlayB173.achievement(achievement, true);
    }

    /** Beta drew the box here each frame; the native toast draws itself. */
    public void tick() {}
}
