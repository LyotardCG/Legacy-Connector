package org.kylebeep.legacyconnector.v1_18_2.client;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.v1_16_5.client.CycleOption1165;

/**
 * The on/off constants of 1.17's and 1.18's {@code Option} that translated mods read, as {@code CycleOption}s (keys and texts from the class initializer of
 * 1.17.1). Each reads and sets the game's own option; the full screen one also switches the window, as the original's setter did.
 */
public final class CycleOptions1182 {
    private CycleOptions1182() {
    }

    /** Built on the first read, not with this class: the options are game objects. */
    private static final class Made {
        static final CycleOption1165 AUTO_JUMP = CycleOption1165.createOnOff("options.autoJump", o -> ((Options) o).autoJump().get(), (o, self, v) -> put(o.autoJump(), v));
        static final CycleOption1165 TOGGLE_CROUCH = toggle("key.sneak", o -> ((Options) o).toggleCrouch().get(), (o, self, v) -> put(o.toggleCrouch(), v));
        static final CycleOption1165 TOGGLE_SPRINT = toggle("key.sprint", o -> ((Options) o).toggleSprint().get(), (o, self, v) -> put(o.toggleSprint(), v));
        static final CycleOption1165 USE_FULLSCREEN = CycleOption1165.createOnOff("options.fullscreen", o -> ((Options) o).fullscreen().get(), (o, self, v) -> put(o.fullscreen(), v));

        private static CycleOption1165 toggle(String key, java.util.function.Function<Object, Object> getter, CycleOption1165.OptionSetter<Object> setter) {
            return CycleOption1165.createBinaryOption(key, Component.translatable("options.key.toggle"), Component.translatable("options.key.hold"), getter, setter);
        }

        private static void put(OptionInstance<Boolean> option, Object value) {
            option.set((Boolean) value);
        }
    }

    public static CycleOption1165 autoJump() {
        return Made.AUTO_JUMP;
    }

    public static CycleOption1165 toggleCrouch() {
        return Made.TOGGLE_CROUCH;
    }

    public static CycleOption1165 toggleSprint() {
        return Made.TOGGLE_SPRINT;
    }

    public static CycleOption1165 useFullscreen() {
        return Made.USE_FULLSCREEN;
    }
}
