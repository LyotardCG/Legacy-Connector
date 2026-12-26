package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;

/** The put-back NBT methods of {@code MobEffectInstance} ({@code EffectNbtLegacy1201Mixin}), asked where 1.21.1's codec wrote or read an effect. */
public final class EffectNbt1201 {
    private EffectNbt1201() {
    }

    /** Implemented by the layer's mixin on {@code MobEffectInstance}. */
    public interface Details {
        /** {@code tag} holds what the codec wrote of this effect. */
        void legacyconnector$written(CompoundTag tag);

        /** This effect was read from {@code tag}; answers the instance to use. */
        MobEffectInstance legacyconnector$read(CompoundTag tag);
    }

    private static final ThreadLocal<MobEffectInstance> READ = new ThreadLocal<>();

    public static void read(MobEffectInstance effect) {
        READ.set(effect);
    }

    /** The instance the codec has read, for the put-back {@code loadSpecifiedEffect}. */
    public static MobEffectInstance read() {
        MobEffectInstance effect = READ.get();
        READ.remove();
        return effect;
    }
}
