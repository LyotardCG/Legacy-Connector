package org.kylebeep.legacyconnector.v1_17_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The two fall sounds 1.21.1 asks for, from a mod's method by height. */
class FallSounds1171Test {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final class Own implements FallSounds1171.FallSound {
        @Override
        public SoundEvent getFallDamageSound(int height) {
            return height > 4 ? SoundEvents.ANVIL_LAND : null;
        }
    }

    @Test
    void bothSoundsComeFromTheMod() {
        var sounds = FallSounds1171.fallSounds(new Own());
        assertEquals(SoundEvents.EMPTY, sounds.small(), "no sound is silence, not a crash");
        assertEquals(SoundEvents.ANVIL_LAND, sounds.big());
    }

    @Test
    void theGamesOwnSounds() {
        assertEquals(SoundEvents.GENERIC_SMALL_FALL, FallSounds1171.superSound(new Own(), 4));
        assertEquals(SoundEvents.GENERIC_BIG_FALL, FallSounds1171.superSound(new Own(), 5));
    }
}
