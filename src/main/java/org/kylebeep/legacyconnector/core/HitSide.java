package org.kylebeep.legacyconnector.core;

/**
 * Which side's enchantments the after-hit effects ask. 1.21.1 has one call for both ({@code EnchantmentHelper.doPostAttackEffectsWithItemSource}); up to
 * 1.20.1 there was one for the hurt entity's ({@code doPostHurtEffects}) and one for the attacker's ({@code doPostDamageEffects}), and a mod may make only one.
 */
public enum HitSide {
    VICTIM, ATTACKER;

    private record Call(HitSide side, Object source) {}

    private static final ThreadLocal<Call> ONLY = new ThreadLocal<>();

    /** Runs {@code call}, in which the effects of the hit with this damage source are this side's only. */
    public void only(Object source, Runnable call) {
        Call before = ONLY.get();
        ONLY.set(new Call(this, source));
        try {
            call.run();
        } finally {
            if (before == null) ONLY.remove();
            else ONLY.set(before);
        }
    }

    /** Whether a mod's own call asks this side alone for the hit. */
    public boolean alone(Object source) {
        Call only = ONLY.get();
        return only != null && only.source == source && only.side == this;
    }

    /** Whether this side is asked for the hit: both are in the game's own call, also in one an effect makes with a damage source of its own. */
    public boolean asked(Object source) {
        Call only = ONLY.get();
        return only == null || only.source != source || only.side == this;
    }
}
