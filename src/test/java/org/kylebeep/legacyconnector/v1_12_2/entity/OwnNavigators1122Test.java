package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityJumpHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.JumpControl;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.OwnNavigators1122;

/** The mob's navigation asks a mod's own navigator, and the helpers do something when a mod calls them. */
class OwnNavigators1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private final int[] jumps = {0}, walked = {0};
    private MobHost1122 host;
    private OwnNavigators1122.Walker mob;
    private PathNavigation game;
    private Path path;

    /** Counts its ticks; the game's own reads a level. */
    private static class Counted extends GroundPathNavigation {
        int[] walked;

        private Counted(Mob mob) {
            super(mob, null);
        }

        @Override
        public void tick() {
            walked[0]++;
        }
    }

    @BeforeEach
    void make() throws Exception {
        host = Allocated.of(MobHost1122.class);
        mob = Allocated.of(OwnNavigators1122.Walker.class);
        Allocated.set(host, MobHost1122.class, "legacy", mob);
        Allocated.set(mob, Entity.class, "mcc$entity", host);
        path = new Path(List.of(new Node(0, 0, 0), new Node(1, 0, 0), new Node(2, 0, 0)), new BlockPos(2, 0, 0), true);
        use(Allocated.of(groundClass()));
        Allocated.set(host, Mob.class, "jumpControl", new JumpControl(host) {
            @Override
            public void tick() {
                jumps[0]++;
            }
        });
    }

    @SuppressWarnings("unchecked")
    private static Class<? extends PathNavigation> groundClass() throws ClassNotFoundException {
        return (Class<? extends PathNavigation>) Class.forName(HostNavigations1122.class.getName() + "$1");
    }

    private void use(PathNavigation navigation) throws Exception {
        game = navigation;
        Allocated.set(game, PathNavigation.class, "mob", host);
        Allocated.set(game, PathNavigation.class, "path", path);
        Allocated.set(host, Mob.class, "navigation", game);
    }

    private OwnNavigators1122.Tube tube() {
        var tube = new OwnNavigators1122.Tube(mob, null);
        mob.own = tube;
        return tube;
    }

    private Object ask(String name) throws Exception {
        var m = game.getClass().getDeclaredMethod(name);
        m.setAccessible(true);
        return m.invoke(game);
    }

    @Test
    void theModDecidesWhenItWalksAndWhatIsReached() throws Exception {
        var tube = tube();
        assertEquals(false, ask("canUpdatePath"));
        tube.inTube = true;
        assertEquals(true, ask("canUpdatePath"));
        ask("followThePath");
        assertEquals(1, tube.followed);
        assertEquals(1, path.getNextNodeIndex());
        tube.givesUp = true;
        ask("followThePath");
        assertNull(game.getPath(), "a navigator that drops its path stops the mob");
    }

    @Test
    void theGameWalksForAPlainNavigatorAndForOneThatFails() {
        assertFalse(new OwnNavigators1122.Plain(mob, null).mcc$follow());
        assertNull(new OwnNavigators1122.Plain(mob, null).mcc$canNavigate());
        var tube = tube();
        tube.broken = true;
        assertFalse(tube.mcc$follow());
        assertFalse(tube.mcc$follow());
        assertEquals(1, tube.followed);
    }

    /** The game's own rule, with a clock and without a search. */
    private static class Clocked extends GroundPathNavigation {
        long now;
        BlockPos target;

        private Clocked(Mob mob) {
            super(mob, null);
        }

        @Override
        public void recomputePath() {
            if (now - timeLastRecompute <= 20) hasDelayedRecomputation = true;
            else if (target != null) {
                timeLastRecompute = now;
                hasDelayedRecomputation = false;
            }
        }

        @Override
        public void tick() {
            if (hasDelayedRecomputation) recomputePath();
        }
    }

    @Test
    void aRefreshThatHadToWaitIsDoneLaterAndForgotten() throws Exception {
        var clocked = Allocated.of(Clocked.class);
        use(clocked);
        var tube = tube();
        clocked.now = 100;
        tube.updatePath();
        assertFalse(tube.canUpdatePathOnTimeout());
        clocked.target = BlockPos.ZERO;
        tube.updatePath();
        assertFalse(tube.canUpdatePathOnTimeout(), "the call without a target did not count");
        tube.updatePath();
        assertTrue(tube.canUpdatePathOnTimeout());
        clocked.now = 121;
        clocked.tick();
        assertFalse(tube.canUpdatePathOnTimeout());
    }

    @Test
    void aHelperCalledByAModWorksAndNobodyWalksTwice() throws Exception {
        var counted = Allocated.of(Counted.class);
        counted.walked = walked;
        use(counted);
        var tube = tube();
        tube.onUpdateNavigation();
        assertEquals(1, walked[0]);
        assertFalse(tube.canUpdatePathOnTimeout());
        new EntityJumpHelper(mob).doJump();
        assertEquals(1, jumps[0]);
        assertTrue(!mob.mcc$inAiStep());
    }
}
