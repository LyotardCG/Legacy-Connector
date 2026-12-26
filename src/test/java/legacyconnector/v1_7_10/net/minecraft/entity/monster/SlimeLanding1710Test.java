package legacyconnector.v1_7_10.net.minecraft.entity.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** What a mod's slime (a pink one, one of a maze) does where it lands, as 1.7.10's EntitySlime.onUpdate. */
class SlimeLanding1710Test {
    private static final class Air extends World {
        List<String> particles;

        Air() {
            super((net.minecraft.world.level.LevelAccessor) null);
        }

        @Override public void spawnParticle(String name, double x, double y, double z, double vx, double vy, double vz) {
            particles.add(name);
        }
    }

    private static final class Pink extends EntitySlime {
        List<String> sounds = new ArrayList<>();

        Pink() {
            super((World) null);
        }

        @Override public String getSlimeParticle() { return "pink"; }
        @Override public int getSlimeSize() { return 4; }
        @Override public void setSlimeSize(int size) {}
        @Override public void setSize(float width, float height) {}
        @Override public void playSound(String name, float volume, float pitch) { sounds.add(name + " " + volume); }
    }

    @BeforeAll static void boot() {
        GameForTests.boot();
    }

    @Test void itSplashesWithItsOwnParticle() throws Exception {
        var air = Allocated.of(Air.class);
        air.particles = new ArrayList<>();
        Allocated.set(air, World.class, "isRemote", true);
        var slime = new Pink();
        slime.mcc$moved(air, true, true);
        assertEquals(0, air.particles.size());
        slime.mcc$moved(air, false, true);
        assertEquals(java.util.Collections.nCopies(32, "pink"), air.particles);
        assertEquals(List.of("mob.slime.big 1.6"), slime.sounds);
        assertEquals(-0.3F, slime.squishAmount, 1e-6F);
        slime.mcc$moved(air, true, true);
        assertEquals(32, air.particles.size());
        slime.mcc$moved(air, true, false);
        assertEquals(0.6F, slime.squishAmount, 1e-6F);
    }
}
