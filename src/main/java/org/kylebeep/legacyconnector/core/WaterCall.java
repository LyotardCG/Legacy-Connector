package org.kylebeep.legacyconnector.core;

/**
 * One call of a legacy entity's {@code handleWaterMovement} by the game. The old game threw the method's answer away and went by the entity's
 * {@code inWater} field afterwards, so the field holds a value of its own during the call: it starts as the state before, and what the mod's method
 * (or the game's own, through {@code super}) leaves in it is the result.
 */
public final class WaterCall {
    public boolean inWater;
    private final Runnable splash;

    public WaterCall(boolean before, Runnable splash) {
        this.inWater = before;
        this.splash = splash;
    }

    /** The game's own method found water: the splash of falling in, once. */
    public void enter() {
        if (!inWater) splash.run();
        inWater = true;
    }
}
