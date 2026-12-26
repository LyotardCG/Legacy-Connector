package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.effect.MobEffectInstance;
import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * The strength (amplifier) of an effect up to 1.20.1: any whole number on the server, a signed byte on its way to the client and in the save, which reads a negative
 * one as 0. 1.21.1 takes 0 to 255 and nothing else. The player's own jump and rise are the client's, so mods gave a jump of 200 (there -56) or of -42 to hold
 * a player down, and the same number throws the player into the sky now. Read from {@code MobEffectInstance}, {@code ClientboundUpdateMobEffectPacket} and the client's
 * packet handler of 1.14.4, 1.16.5 and 1.20.1.
 *
 * <p>Only what a legacy mod's code gives counts: the same number in a command is this version's.
 */
public final class EffectStrength1201 {
    /** On every {@code MobEffectInstance}. */
    public interface Given {
        /** The strength when a legacy mod gave it and the versions differ about it, else 0. */
        int legacyconnector$oldStrength();

        /** Client: the strength as it was sent. */
        void legacyconnector$sentStrength(int strength);
    }

    private EffectStrength1201() {}

    /** Whether the versions read the number alike. */
    static boolean same(int strength) {
        return strength >= 0 && strength <= 127;
    }

    /** Asked for the rare other numbers only: a look at the callers. */
    public static boolean old(int strength) {
        return !same(strength) && DamageRules1201.inPlace(LegacyCallers.callerWrittenFor());
    }

    /** What the client is told. */
    public static int sent(MobEffectInstance effect, int strength) {
        return sent(strength, ((Given) effect).legacyconnector$oldStrength());
    }

    static int sent(int strength, int old) {
        return old == 0 ? strength : (byte) old;
    }

    /** What the save keeps. */
    public static int saved(int strength, int old) {
        return old == 0 ? strength : Math.max((byte) old, 0);
    }
}
