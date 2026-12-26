package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.block.FlowerBlock;

/**
 * What a flower gives a suspicious stew: up to 1.20.1 two methods a mod's flower could override, the effect and its duration in ticks, 1.21.1 asks for one
 * list. A flower with an override of either answers the list made of them (mc-defaults.tsv), the other half from the values its constructor was given.
 */
public final class FlowerEffects1201 {
    private FlowerEffects1201() {}

    /** Has its own {@code getSuspiciousEffect()}. */
    public interface OldEffect {
        MobEffect getSuspiciousEffect();
    }

    /** The same under its name up to 1.19.2. */
    public interface OldStewEffect {
        MobEffect getSuspiciousStewEffect();
    }

    /** Has its own {@code getEffectDuration()}. */
    public interface OldDuration {
        int getEffectDuration();
    }

    /** Built on first use: this helper's own initialiser loads no game class (HelperStaticInitTest). */
    private static final class Handles {
        static final MethodHandle EFFECTS;

        static {
            try {
                EFFECTS = MethodHandles.privateLookupIn(FlowerBlock.class, MethodHandles.lookup()).findSpecial(FlowerBlock.class, "getSuspiciousEffects",
                        MethodType.methodType(SuspiciousStewEffects.class), FlowerBlock.class);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /** The effects given to the constructor, whatever the flower overrides. */
    private static SuspiciousStewEffects own(Object self) {
        if (!(self instanceof FlowerBlock flower)) return SuspiciousStewEffects.EMPTY;
        try {
            return (SuspiciousStewEffects) Handles.EFFECTS.invoke(flower);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    private static SuspiciousStewEffects.Entry first(Object self) {
        List<SuspiciousStewEffects.Entry> all = own(self).effects();
        return all.isEmpty() ? null : all.get(0);
    }

    /** 1.21.1's {@code getSuspiciousEffects()} of such a flower. */
    public static SuspiciousStewEffects effects(Object self) {
        SuspiciousStewEffects.Entry first = first(self);
        MobEffect effect = self instanceof OldEffect old ? old.getSuspiciousEffect() : self instanceof OldStewEffect old ? old.getSuspiciousStewEffect()
                : first == null ? null : first.effect().value();
        if (effect == null) return own(self);
        int duration = self instanceof OldDuration old ? old.getEffectDuration() : first == null ? 0 : first.duration();
        return new SuspiciousStewEffects(List.of(new SuspiciousStewEffects.Entry(HolderCompat.holder(effect), duration)));
    }

    /** {@code super.getSuspiciousEffect()}. */
    public static MobEffect superEffect(FlowerBlock flower) {
        SuspiciousStewEffects.Entry first = first(flower);
        return first == null ? null : first.effect().value();
    }

    /** {@code super.getEffectDuration()}. */
    public static int superDuration(FlowerBlock flower) {
        SuspiciousStewEffects.Entry first = first(flower);
        return first == null ? 0 : first.duration();
    }
}
