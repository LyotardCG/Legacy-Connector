package legacyconnector.vb1_7_3.net.minecraft.client.util;

/**
 * Beta 1.7.3 {@code Timer}: how many game ticks the client ran per second. The game had it in a private field, so a mod that slows or speeds
 * up time puts a new one there ({@code ModLoader.setPrivateValue(Minecraft.class, minecraft, "T", new Timer(ticksPerSecond))}); the layer
 * hands its rate to the native tick rate ({@code TimerB173}).
 */
public class Timer {
    public float tps;
    private double timeSec;
    public int ticksThisFrame;
    public float partialTick;
    public float tpsScale = 1.0F;
    public float tickDelta;
    private long prevTickTime;
    private long prevCorrectionTime;
    private long cooldownTickTime;
    private double tickTimeCorrection = 1.0;

    public Timer(float ticksPerSecond) {
        tps = ticksPerSecond;
        prevTickTime = System.currentTimeMillis();
        prevCorrectionTime = System.nanoTime() / 1000000L;
    }

    /** Beta advanced its clock here once a frame, at most ten ticks at a time and never more than a second. */
    public void advance() {
        long now = System.currentTimeMillis();
        long passed = now - prevTickTime;
        long nano = System.nanoTime() / 1000000L;
        double seconds = nano / 1000.0;
        if (passed > 1000L || passed < 0L) {
            timeSec = seconds;
        } else {
            cooldownTickTime += passed;
            if (cooldownTickTime > 1000L) {
                double drift = (double) cooldownTickTime / (nano - prevCorrectionTime);
                tickTimeCorrection += (drift - tickTimeCorrection) * 0.2F;
                prevCorrectionTime = nano;
                cooldownTickTime = 0L;
            }
            if (cooldownTickTime < 0L) prevCorrectionTime = nano;
        }
        prevTickTime = now;
        double elapsed = Math.max(0, Math.min(1, (seconds - timeSec) * tickTimeCorrection));
        timeSec = seconds;
        tickDelta = (float) (tickDelta + elapsed * tpsScale * tps);
        ticksThisFrame = (int) tickDelta;
        tickDelta -= ticksThisFrame;
        if (ticksThisFrame > 10) ticksThisFrame = 10;
        partialTick = tickDelta;
    }
}
