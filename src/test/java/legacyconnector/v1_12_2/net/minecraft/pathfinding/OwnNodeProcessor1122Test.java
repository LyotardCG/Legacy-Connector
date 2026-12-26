package legacyconnector.v1_12_2.net.minecraft.pathfinding;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.8.9 gave a node processor the walker with every question; one of a mod need not keep it from {@code init}. */
class OwnNodeProcessor1122Test {
    private static final class Straight extends NodeProcessor {
        Entity asked;

        @Override public void init(IBlockAccess world, EntityLiving mob) {}
        @Override public void postProcess() {}
        @Override public PathPoint getStart() { return null; }
        @Override public PathPoint getPathPointToCoords(double x, double y, double z) { return null; }
        @Override public int findPathOptions(PathPoint[] options, PathPoint at, PathPoint to, float far) { return 0; }
        @Override public PathPoint getPathPointTo(Entity mob) { return new PathPoint(0, 0, 0); }
        @Override public PathPoint getPathPointToCoords(Entity mob, double x, double y, double z) { return new PathPoint(1, 0, 0); }
        @Override public int findPathOptions(PathPoint[] options, Entity mob, PathPoint at, PathPoint to, float far) {
            asked = mob;
            options[0] = to;
            return 1;
        }
    }

    @BeforeAll static void boot() {
        GameForTests.boot();
    }

    @Test void theWalkerComesWithEveryQuestion() throws Exception {
        var walker = Allocated.of(EntityZombie.class);
        var processor = new Straight();
        assertNotNull(new PathFinder(processor).findPath(null, walker, new BlockPos(1, 0, 0), 16.0F));
        assertSame(walker, processor.asked);
    }
}
