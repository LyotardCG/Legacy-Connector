package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.Map;
import net.minecraft.client.multiplayer.PlayerInfo;

/**
 * 1.19.2 {@code PlayerInfo}'s tab-list health fields ({@code lastHealth}, {@code displayHealth}, {@code lastHealthTime}, {@code healthBlinkTime}) with their
 * getters and setters. 1.20 moved the tab-list heart state into the overlay ({@code PlayerTabOverlay.HealthState}); mods that draw the tab hearts
 * themselves keep their state in these fields, so each player entry keeps them here. Until a mod sets one, the getters answer what the 1.21.1 tab
 * overlay holds for that player (its {@code HealthState}: last value, displayed value, blink end in gui ticks, the same unit as 1.19.2's blink
 * time), else the loaded client entity's health (rounded up, as the tab list showed it), else 0. {@code lastHealthTime} was wall-clock
 * milliseconds in 1.19.2 and the overlay counts ticks, so it is only what a mod set. {@code renderVisibilityId} (the tab list frame that last drew the
 * entry; a heart renderer compares it with the current frame to keep its state across frames) is kept per entry too, 0 until set.
 */
public final class PlayerInfo1192 {
    private PlayerInfo1192() {}

    private static final class Health {
        int lastHealth;
        int displayHealth;
        long lastHealthTime;
        long healthBlinkTime;
        long renderVisibilityId;
        boolean healthSet, displaySet, blinkSet;
    }

    private static volatile java.lang.reflect.Field states, lastValue, displayedValue, blinkUntilTick;
    private static volatile boolean looked;

    /** The 1.21.1 tab overlay's health state for this player, or null (no client, no state, or its fields cannot be read). */
    private static Object overlayState(PlayerInfo info) {
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc == null || mc.gui == null || info == null || info.getProfile() == null) return null;
            if (!looked) {
                synchronized (PlayerInfo1192.class) {
                    if (!looked) {
                        try {
                            java.lang.reflect.Field f = net.minecraft.client.gui.components.PlayerTabOverlay.class.getDeclaredField("healthStates");
                            f.setAccessible(true);
                            Class<?> hs = Class.forName("net.minecraft.client.gui.components.PlayerTabOverlay$HealthState", false,
                                    net.minecraft.client.gui.components.PlayerTabOverlay.class.getClassLoader());
                            java.lang.reflect.Field a = hs.getDeclaredField("lastValue"), b = hs.getDeclaredField("displayedValue"),
                                    c = hs.getDeclaredField("blinkUntilTick");
                            a.setAccessible(true);
                            b.setAccessible(true);
                            c.setAccessible(true);
                            lastValue = a;
                            displayedValue = b;
                            blinkUntilTick = c;
                            states = f;
                        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                            states = null;
                        }
                        looked = true;
                    }
                }
            }
            if (states == null) return null;
            Object map = states.get(mc.gui.getTabList());
            return map instanceof Map<?, ?> m ? m.get(info.getProfile().getId()) : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static int overlayInt(PlayerInfo info, java.lang.reflect.Field field) {
        Object state = overlayState(info);
        if (state != null && field != null) {
            try {
                return field.getInt(state);
            } catch (ReflectiveOperationException | RuntimeException e) {
                // fall through to the entity
            }
        }
        return entityHealth(info);
    }

    /** The loaded client entity's health, rounded up (the tab list's health score), or 0. */
    private static int entityHealth(PlayerInfo info) {
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc == null || mc.level == null || info == null || info.getProfile() == null) return 0;
            net.minecraft.world.entity.player.Player p = mc.level.getPlayerByUUID(info.getProfile().getId());
            return p == null ? 0 : net.minecraft.util.Mth.ceil(p.getHealth());
        } catch (RuntimeException | LinkageError e) {
            return 0;
        }
    }

    private static final Map<PlayerInfo, Health> HEALTH = new com.google.common.collect.MapMaker().weakKeys().makeMap();

    private static Health of(PlayerInfo info) {
        return HEALTH.computeIfAbsent(info, i -> new Health());
    }

    private static Health peek(PlayerInfo info) {
        return info == null ? null : HEALTH.get(info);
    }

    public static int getLastHealth(PlayerInfo info) {
        Health h = peek(info);
        return h != null && h.healthSet ? h.lastHealth : overlayInt(info, lastValue);
    }

    public static void setLastHealth(PlayerInfo info, int value) {
        Health h = of(info);
        h.lastHealth = value;
        h.healthSet = true;
    }

    public static int getDisplayHealth(PlayerInfo info) {
        Health h = peek(info);
        return h != null && h.displaySet ? h.displayHealth : overlayInt(info, displayedValue);
    }

    public static void setDisplayHealth(PlayerInfo info, int value) {
        Health h = of(info);
        h.displayHealth = value;
        h.displaySet = true;
    }

    public static long getLastHealthTime(PlayerInfo info) {
        Health h = peek(info);
        return h == null ? 0L : h.lastHealthTime;
    }

    public static void setLastHealthTime(PlayerInfo info, long value) {
        of(info).lastHealthTime = value;
    }

    public static long getHealthBlinkTime(PlayerInfo info) {
        Health h = peek(info);
        if (h != null && h.blinkSet) return h.healthBlinkTime;
        Object state = overlayState(info);
        try {
            return state != null && blinkUntilTick != null ? blinkUntilTick.getLong(state) : 0L;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0L;
        }
    }

    public static void setHealthBlinkTime(PlayerInfo info, long value) {
        Health h = of(info);
        h.healthBlinkTime = value;
        h.blinkSet = true;
    }

    public static long getRenderVisibilityId(PlayerInfo info) {
        Health h = peek(info);
        return h == null ? 0L : h.renderVisibilityId;
    }

    public static void setRenderVisibilityId(PlayerInfo info, long value) {
        of(info).renderVisibilityId = value;
    }
}
