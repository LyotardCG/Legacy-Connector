package org.kylebeep.legacyconnector.v1_19_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BasePressurePlateBlock;

/**
 * A pressure plate's click. Up to 1.19.2 the plate's class played it ({@code playOnSound}, {@code playOffSound}: silent wool plates, plates with a sound of
 * their own); 1.19.3 plays the sound of the plate's block set. {@code PlateSounds1192Mixin} asks the overrides, which forward/1.19.2/mc-bridges.tsv marks with
 * the interfaces here; super calls play what the game's class would.
 */
public final class PlateSounds1192 {
    private PlateSounds1192() {}

    /** A plate with its own {@code playOnSound}. */
    public interface On {
        void playOnSound(LevelAccessor level, BlockPos pos);
    }

    /** A plate with its own {@code playOffSound}. */
    public interface Off {
        void playOffSound(LevelAccessor level, BlockPos pos);
    }

    /** Whether the plate's own class answered for this click. */
    public static boolean played(Object plate, boolean pressed, LevelAccessor level, BlockPos pos) {
        if (pressed && plate instanceof On own) {
            own.playOnSound(level, pos);
            return true;
        }
        if (!pressed && plate instanceof Off own) {
            own.playOffSound(level, pos);
            return true;
        }
        return false;
    }

    /** {@code super.playOnSound(level, pos)}. */
    public static void superOn(BasePressurePlateBlock plate, LevelAccessor level, BlockPos pos) {
        click(level, pos, plate.type.pressurePlateClickOn());
    }

    /** {@code super.playOffSound(level, pos)}. */
    public static void superOff(BasePressurePlateBlock plate, LevelAccessor level, BlockPos pos) {
        click(level, pos, plate.type.pressurePlateClickOff());
    }

    private static void click(LevelAccessor level, BlockPos pos, SoundEvent sound) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
