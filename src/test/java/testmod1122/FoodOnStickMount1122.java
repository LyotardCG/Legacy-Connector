package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mount that names its rider always and follows them only while they hold its food; made without its constructor. */
public class FoodOnStickMount1122 extends EntityCreature {
    public Entity rider;
    public boolean food;

    public FoodOnStickMount1122(World world) { super(world); }
    @Override public Entity getControllingPassenger() { return rider; }
    @Override public boolean canBeSteered() { return food; }

    /** Says itself who steers; the game asked only this then. */
    public static class Own extends FoodOnStickMount1122 {
        public Own(World world) { super(world); }
        @Override public boolean canPassengerSteer() { return rider != null; }
    }
}
