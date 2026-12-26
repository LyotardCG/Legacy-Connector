package org.kylebeep.legacyconnector.v1_20_1.compat.ironsspells;

import net.minecraft.client.KeyMapping;

/** Stands in for {@code KeyState} of older versions: a key's state against the one at the last {@link #update()}. Client only. */
public class KeyState {
    private final KeyMapping key;
    private int heldTicks;

    public KeyState(KeyMapping key) {
        this.key = key;
    }

    public boolean wasPressed() {
        return heldTicks == 0 && key.isDown();
    }

    public boolean wasReleased() {
        return heldTicks > 0 && !key.isDown();
    }

    public boolean wasHeldMoreThan(int ticks) {
        return heldTicks >= ticks;
    }

    public boolean isHeld() {
        return heldTicks > 0;
    }

    public void update() {
        heldTicks = key.isDown() ? heldTicks + 1 : 0;
    }
}
