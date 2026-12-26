package testmod1122;

/** A mod's own experience orb. */
public class Orb1122 extends legacyconnector.v1_12_2.net.minecraft.entity.item.EntityXPOrb {
    public int removed;

    public Orb1122(legacyconnector.v1_12_2.net.minecraft.world.World world) {
        super(world);
    }

    @Override
    public void setDead() {
        removed++;
    }
}
