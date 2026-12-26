package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.NodeProcessor;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.PathPoint;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.WalkNodeProcessor;

/** Path finding processors as the loader leaves them: of a 1.8.9 mod (its methods are given the entity), of a 1.12 mod. */
public final class OldNodeProcessors {
    private OldNodeProcessors() {}

    public static final PathPoint START = new PathPoint(1, 2, 3);

    /** Abstract for javac only: a 1.8.9 jar's class is not, and has none of 1.12's methods either. */
    public abstract static class Of189 extends NodeProcessor {
        public Entity asked;

        @Override
        public PathPoint getPathPointTo(Entity mob) {
            asked = mob;
            return new PathPoint(1, 2, 3);
        }

        @Override
        public PathPoint getPathPointToCoords(Entity mob, double x, double y, double z) {
            return new PathPoint((int) x, (int) y, (int) z);
        }

        @Override
        public int findPathOptions(PathPoint[] options, Entity mob, PathPoint current, PathPoint target, float distance) {
            asked = mob;
            options[0] = openPoint(current.x + 1, current.y, current.z);
            return 1;
        }
    }

    public static class Of1122 extends WalkNodeProcessor {
        @Override
        public PathPoint getStart() {
            return START;
        }

        @Override
        public int findPathOptions(PathPoint[] options, PathPoint current, PathPoint target, float distance) {
            return 7;
        }
    }
}
