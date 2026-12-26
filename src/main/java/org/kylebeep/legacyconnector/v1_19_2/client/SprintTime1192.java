package org.kylebeep.legacyconnector.v1_19_2.client;

/**
 * {@code LocalPlayer.sprintTime}, a public field up to 1.19.2: counted up every tick and set to 0 when the player starts or stops sprinting. The game
 * dropped it unused; mods read it, so the layer counts it on ({@code LocalPlayerSprintTime1192Mixin} implements this on the player).
 */
public interface SprintTime1192 {
    int legacyconnector$getSprintTime();

    void legacyconnector$setSprintTime(int ticks);
}
