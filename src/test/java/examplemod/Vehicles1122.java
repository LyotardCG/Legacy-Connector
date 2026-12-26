package examplemod;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Vehicles as a mod declares them: outside the layer's packages, where the override lookup stops. */
public final class Vehicles1122 {
    private Vehicles1122() {}

    public static class Plain extends Entity {
        public Plain(World world) {
            super(world);
        }

        @Override
        public void entityInit() {}

        @Override
        public void readEntityFromNBT(NBTTagCompound compound) {}

        @Override
        public void writeEntityToNBT(NBTTagCompound compound) {}
    }

    public static class Easel18 extends Plain {
        public Easel18(World world) {
            super(world);
        }

        @Override
        public void updateRiderPosition() {}
    }

    public static class Vehicle112 extends Plain {
        public Vehicle112(World world) {
            super(world);
        }

        @Override
        public void updatePassenger(Entity passenger) {}
    }
}
