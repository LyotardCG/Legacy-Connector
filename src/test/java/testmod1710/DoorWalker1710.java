package testmod1710;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathEntity;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathNavigate;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A creature that stands where a test puts it and notes what its navigator is told (made without a constructor). */
public class DoorWalker1710 extends EntityCreature {
    public World in;
    public double x, y, z;
    public Notes navigator;

    protected DoorWalker1710() {
        super((World) null);
    }

    public DoorWalker1710 at(World world, double x, double y, double z) {
        in = world;
        this.x = x;
        this.y = y;
        this.z = z;
        if (navigator == null) navigator = new Notes(this);
        return this;
    }

    @Override public World mcc$world() { return in; }
    @Override public double mcc$x() { return x; }
    @Override public double mcc$y() { return y; }
    @Override public double mcc$z() { return z; }
    @Override public PathNavigate getNavigator() { return navigator; }
    /** Always the chance the tasks wait for. */
    @Override public Random getRNG() {
        return new Random() {
            @Override public int nextInt(int bound) { return 0; }
        };
    }

    @Override public double getDistanceSq(double toX, double toY, double toZ) {
        return (x - toX) * (x - toX) + (y - toY) * (y - toY) + (z - toZ) * (z - toZ);
    }

    public static class Notes extends PathNavigate {
        public final List<String> log = new ArrayList<>();
        public boolean breaks = true;
        public boolean done;

        Notes(DoorWalker1710 of) {
            super(of, null);
        }

        @Override public boolean tryMoveToXYZ(double x, double y, double z, double speed) {
            log.add(String.format(Locale.ROOT, "walk %.1f %.1f %.1f %.1f", x, y, z, speed));
            return true;
        }

        @Override public PathEntity getPathToXYZ(double x, double y, double z) {
            log.add(String.format(Locale.ROOT, "path %.1f %.1f %.1f doors %s", x, y, z, breaks));
            return new PathEntity((net.minecraft.world.level.pathfinder.Path) null);
        }

        @Override public boolean setPath(PathEntity path, double speed) { return log.add("follow " + speed); }
        @Override public void setBreakDoors(boolean b) { breaks = b; }
        @Override public boolean getCanBreakDoors() { return breaks; }
        @Override public void setEnterDoors(boolean b) { log.add("enter " + b); }
        @Override public boolean noPath() { return done; }
    }
}
