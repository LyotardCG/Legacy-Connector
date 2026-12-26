package legacyconnector.v1_12_2.mezz.jei.gui.ingredients;

import java.util.List;

/** JEI 4's (1.12.2) turn of a slot through its ingredients, one a second; it stands still while shift is held. */
public class CycleTimer {
    private static final int cycleTime = 1000;
    private long startTime;
    private long drawTime;
    private long pausedDuration;

    public CycleTimer(int offset) {
        long time = System.currentTimeMillis();
        this.startTime = time - (long) offset * cycleTime;
        this.drawTime = time;
    }

    /** The one to show now, or null for an empty list. */
    public <T> T getCycledItem(List<T> list) {
        if (list.isEmpty()) return null;
        return list.get((int) ((drawTime - startTime) / cycleTime % list.size()));
    }

    public void onDraw() {
        long now = System.currentTimeMillis();
        if (legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreen.isShiftKeyDown()) {
            pausedDuration = now - drawTime;
            return;
        }
        startTime += pausedDuration;
        pausedDuration = 0;
        drawTime = now;
    }
}
