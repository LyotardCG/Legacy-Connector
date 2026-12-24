package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.mojang.blaze3d.audio.Listener;
import net.minecraft.world.phys.Vec3;

/** 1.16 sound engine members 1.19+ reshaped (round 10, blaze3d rows). */
public final class Audio1165 {
    private Audio1165() {}

    /** 1.16 {@code Listener.getListenerPosition()}: 1.19.4 keeps the listener's position in its transform. */
    public static Vec3 listenerPosition(Listener listener) {
        return listener.getTransform().position();
    }
}
