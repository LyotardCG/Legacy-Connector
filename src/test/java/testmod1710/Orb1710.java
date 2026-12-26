package testmod1710;

/** A mod's own experience orb. */
public class Orb1710 extends legacyconnector.v1_7_10.net.minecraft.entity.item.EntityXPOrb {
    public int removed;

    public Orb1710(legacyconnector.v1_7_10.net.minecraft.world.World world) {
        super(world);
    }

    @Override
    public void setDead() {
        removed++;
    }
}
