package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's mobs that watch their health: one with its own heal and setHealth, one without. */
public final class Healed1122 {
    private Healed1122() {}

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
