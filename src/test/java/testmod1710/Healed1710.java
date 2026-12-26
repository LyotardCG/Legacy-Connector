package testmod1710;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's mobs that watch their health: one with its own heal and setHealth, one without. */
public final class Healed1710 {
    private Healed1710() {}

    public static class Golem extends EntityCreature {
        public List<String> asked = new ArrayList<>();

        public Golem() {
            super((World) null);
        }

        @Override
        public void setHealth(float health) {
            super.setHealth(health);
            asked.add("set " + health);
        }

        @Override
        public void heal(float amount) {
            asked.add("heal " + amount);
            if (amount < 100.0F) super.heal(amount);
        }
    }

    public static class Plain extends EntityCreature {
        public Plain() {
            super((World) null);
        }
    }
}
