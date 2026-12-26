package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.swap.PlayerSwapRuntime;
import org.kylebeep.legacyconnector.core.swap.SwapSlot;

/** The order and the failure rule of the 1.0 to 1.4.7 player hook API's callbacks, over plain classes with the callbacks' names. */
class PlayerHooksTest {
    static final List<String> LOG = new ArrayList<>();

    public static class First {
        public void beforeOnUpdate() {
            LOG.add("before 1");
        }

        public void afterOnUpdate() {
            LOG.add("after 1");
        }

        public boolean isSneaking() {
            return true;
        }

        public void heal(int amount) {}
    }

    public static class Second {
        public void beforeOnUpdate() {
            LOG.add("before 2");
            throw new IllegalStateException("an add-on that throws");
        }

        public void afterOnUpdate() {
            LOG.add("after 2");
        }

        public int getEntityBrightnessForRender(float partialTicks) {
            return (int) (partialTicks * 10);
        }

        public boolean attackEntityFrom(Object source, int amount) {
            throw new IllegalStateException("an override that throws");
        }
    }

    private static List<Object> both() {
        LOG.clear();
        return List.of(new First(), new Second());
    }

    private static Object game(Object answer) {
        LOG.add("game");
        return answer;
    }

    @Test
    void callbacksRunAroundTheGameAndAFailureCostsOnlyItself() {
        assertSame(PlayerSwapRuntime.VOID, PlayerHooks.runForTest(both(), SwapSlot.TICK, new Object[0], () -> game(null)));
        assertEquals(List.of("before 2", "before 1", "game", "after 1", "after 2"), LOG);
    }

    @Test
    void anOverrideReplacesTheGame() {
        assertEquals(true, PlayerHooks.runForTest(both(), SwapSlot.SNEAKING, new Object[0], () -> game(false)));
        assertEquals(5, PlayerHooks.runForTest(both(), SwapSlot.BRIGHTNESS, new Object[] {0.5F}, () -> game(0)));
        assertTrue(LOG.isEmpty());
    }

    @Test
    void theGameRunsInPlaceOfAnOverrideThatThrows() {
        assertEquals(false, PlayerHooks.runForTest(both(), SwapSlot.HURT, new Object[] {null, 3}, () -> game(false)));
        assertEquals(List.of("game"), LOG);
    }

    @Test
    void callbacksWithoutAPlaceAreNamed() {
        assertEquals(java.util.Set.of("heal"), PlayerHooks.callbacks(First.class).noPlace);
        assertEquals(java.util.Set.of(SwapSlot.TICK, SwapSlot.SNEAKING), PlayerHooks.callbacks(First.class).bySlot.keySet());
    }

    public static class Saver {
        public void beforeWriteEntityToNBT(StringBuilder tag) {
            tag.append("saved ");
        }

        public void readEntityFromNBT(StringBuilder tag) {
            LOG.add("read " + tag);
        }

        public float getCurrentPlayerStrVsBlock(String block) {
            return PlayerHooks.nextSpeed(this, null, null) * 2;
        }
    }

    public static class Faster {
        public float getCurrentPlayerStrVsBlock(String block) {
            return PlayerHooks.nextSpeed(this, null, null) + 1;
        }
    }

    @Test
    void savedDataAndMiningSpeed() {
        LOG.clear();
        List<Object> all = List.of(new Saver(), new First());
        StringBuilder tag = new StringBuilder();
        PlayerHooks.write(all, tag);
        PlayerHooks.read(all, tag);
        assertEquals(List.of("read saved "), LOG);
        assertTrue(PlayerHooks.hasSpeed(all));
        assertEquals(6F, PlayerHooks.speed(all, "stone", 3F));
        assertEquals(7F, PlayerHooks.speed(List.of(new Saver(), new Faster()), "stone", 3F), "the last registered first, its super call reaches the one before");
        assertEquals(java.util.Set.of(), PlayerHooks.callbacks(Saver.class).noPlace);
    }
}
