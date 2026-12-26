package org.kylebeep.legacyconnector.v1_17_1.migrate;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;

/**
 * {@code LivingEntity.getFallDamageSound(height)} of 1.17 and older, which a mob overrides to land with a sound of its own. 1.18 asks for both sounds
 * at once ({@code getFallSounds()}) and made the old method private.
 */
public final class FallSounds1171 {
    /** A fall of more than four blocks has the big sound; the mod's method is asked with a height on each side of that. */
    private static final int SMALL = 1, BIG = 5;

    private FallSounds1171() {}

    /** Put on a translated mob class that overrides the method (forward/1.17.1/mc-bridges.tsv). */
    public interface FallSound {
        SoundEvent getFallDamageSound(int height);
    }

    /** The {@code getFallSounds()} of such a class. */
    public static LivingEntity.Fallsounds fallSounds(Object self) {
        FallSound own = (FallSound) self;
        return new LivingEntity.Fallsounds(orSilent(own.getFallDamageSound(SMALL)), orSilent(own.getFallDamageSound(BIG)));
    }

    private static SoundEvent orSilent(SoundEvent sound) {
        return sound == null ? SoundEvents.EMPTY : sound;
    }

    /** {@code mob.getFallDamageSound(height)}. */
    public static SoundEvent of(LivingEntity entity, int height) {
        if (entity instanceof FallSound own) return own.getFallDamageSound(height);
        var sounds = entity.getFallSounds();
        return height < BIG ? sounds.small() : sounds.big();
    }

    /** {@code super.getFallDamageSound(height)}: the game's own sounds for this kind of entity (its {@code getFallSounds()} would ask the mod again). */
    public static SoundEvent superSound(Object self, int height) {
        boolean small = height < BIG;
        if (self instanceof Monster) return small ? SoundEvents.HOSTILE_SMALL_FALL : SoundEvents.HOSTILE_BIG_FALL;
        if (self instanceof Player) return small ? SoundEvents.PLAYER_SMALL_FALL : SoundEvents.PLAYER_BIG_FALL;
        if (self instanceof ArmorStand) return SoundEvents.ARMOR_STAND_FALL;
        return small ? SoundEvents.GENERIC_SMALL_FALL : SoundEvents.GENERIC_BIG_FALL;
    }
}
