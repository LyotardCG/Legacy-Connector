package org.kylebeep.legacyconnector.core.recipe;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.recipe.EqualGrids.Cell;
import org.kylebeep.legacyconnector.core.recipe.EqualGrids.Grid;
import org.kylebeep.legacyconnector.core.recipe.EqualGrids.Key;
import org.kylebeep.legacyconnector.core.recipe.EqualGrids.Left;

class EqualGridsTest {
    private static final String OLD = "1.7.10";

    private static Key key(String s) {
        int at = s.indexOf('#');
        return at < 0 ? new Key(s, null) : new Key(s.substring(0, at), s.substring(at + 1));
    }

    /** "a|b" takes a or b, "" is an empty cell. */
    private static Cell cell(String s) {
        if (s.isEmpty()) return Cell.EMPTY;
        List<Key> keys = new ArrayList<>();
        for (String k : s.split("\\|")) keys.add(key(k));
        return new Cell(keys);
    }

    private static Grid grid(String id, int w, int h, boolean mirrors, String result, int count, int tier, String family, String... cells) {
        List<Cell> list = new ArrayList<>();
        for (String c : cells) list.add(cell(c));
        return new Grid(id, w, h, mirrors, list, key(result), count, 64, tier, 0, family);
    }

    private static Grid shaped(String id, int w, int h, String result, int count, int tier, String family, String... cells) {
        return grid(id, w, h, true, result, count, tier, family, cells);
    }

    private static Grid loose(String id, String result, int count, int tier, String family, String... cells) {
        return grid(id, 0, 0, false, result, count, tier, family, cells);
    }

    @Test
    void theFirstTierWinsAndTheOtherResultComesFromAnExchange() {
        var plan = EqualGrids.plan(List.of(
                shaped("mod:prismarine", 2, 2, "mod:prismarine", 1, 1, OLD, "shard", "shard", "shard", "shard"),
                shaped("minecraft:stick", 1, 2, "stick", 4, 0, null, "plank", "plank"),
                shaped("minecraft:prismarine", 2, 2, "prismarine", 1, 0, null, "shard", "shard", "shard", "shard")));
        assertArrayEquals(new int[] {2, 1, 0}, plan.order());
        assertEquals(1, plan.clashes().size());
        assertEquals(Left.EXCHANGE, plan.clashes().get(0).left());
        var x = plan.exchanges().get(0);
        assertEquals("prismarine", x.from().item());
        assertEquals("mod:prismarine", x.to().item());
        assertEquals(1, x.give());
        assertEquals(1, x.get());
    }

    @Test
    void theExchangeKeepsTheRatioOfTheGrid() {
        var plan = EqualGrids.plan(List.of(shaped("v", 1, 1, "v", 6, 0, null, "in"), shaped("l", 1, 1, "l", 4, 1, OLD, "in")));
        assertEquals(3, plan.exchanges().get(0).give());
        assertEquals(2, plan.exchanges().get(0).get());
    }

    @Test
    void theSameResultIsNoClashAndModernRecipesAreLeftAlone() {
        var plan = EqualGrids.plan(List.of(
                shaped("mod:chest", 1, 1, "chest", 1, 1, OLD, "in"), shaped("chest", 1, 1, "chest", 1, 0, null, "in"),
                shaped("a:x", 1, 1, "x", 1, 4, null, "other"), shaped("b:y", 1, 1, "y", 1, 0, null, "other")));
        assertTrue(plan.clashes().isEmpty());
        assertArrayEquals(new int[] {0, 1, 2, 3}, plan.order());
    }

    @Test
    void aRecipeThatTakesMoreThanTheFirstOneNeedsNoExchange() {
        var plan = EqualGrids.plan(List.of(shaped("v", 1, 1, "v", 1, 0, null, "iron"), shaped("l", 1, 1, "l", 1, 1, OLD, "iron|steel")));
        assertEquals(Left.OTHER_INGREDIENTS, plan.clashes().get(0).left());
        assertTrue(plan.exchanges().isEmpty());
    }

    @Test
    void anItemWithAnotherRecipeNeedsNoExchange() {
        var plan = EqualGrids.plan(List.of(shaped("v", 1, 1, "v", 1, 0, null, "iron"), shaped("l", 1, 1, "l", 1, 1, OLD, "iron"),
                shaped("l2", 1, 1, "l", 1, 1, OLD, "gold")));
        assertEquals(Left.OTHER_RECIPE, plan.clashes().get(0).left());
        assertTrue(plan.exchanges().isEmpty());
    }

    @Test
    void twoModsOfOneVersionKeepTheirOldClash() {
        var plan = EqualGrids.plan(List.of(shaped("a:x", 1, 1, "x", 1, 1, OLD, "iron"), shaped("b:y", 1, 1, "y", 1, 1, OLD, "iron")));
        assertEquals(Left.AS_BEFORE, plan.clashes().get(0).left());
        assertEquals("a:x", plan.clashes().get(0).first().id());
        assertTrue(plan.exchanges().isEmpty());
        assertEquals(1, EqualGrids.plan(List.of(shaped("a:x", 1, 1, "x", 1, 1, OLD, "iron"), shaped("b:y", 1, 1, "y", 1, 3, "1.12.2", "iron"))).exchanges().size());
    }

    @Test
    void noExchangeThatMakesItemsFromNothing() {
        // 1 plank block -> 1 v or 4 l; two l make a v again: v -> 4 l -> 2 v
        var gain = EqualGrids.plan(List.of(shaped("v", 1, 1, "v", 1, 0, null, "log"), shaped("l", 1, 1, "l", 4, 1, OLD, "log"),
                loose("back", "v", 1, 1, OLD, "l", "l")));
        assertEquals(Left.NOTHING, gain.clashes().get(0).left());
        assertTrue(gain.exchanges().isEmpty());
        // over a third item
        var longer = EqualGrids.plan(List.of(shaped("v", 1, 1, "v", 1, 0, null, "log"), shaped("l", 1, 1, "l", 4, 1, OLD, "log"),
                loose("one", "z", 1, 1, OLD, "l", "l"), loose("two", "v", 1, 1, OLD, "z")));
        assertTrue(longer.exchanges().isEmpty());
        // four of them for one is even
        var even = EqualGrids.plan(List.of(shaped("v", 1, 1, "v", 1, 0, null, "log"), shaped("l", 1, 1, "l", 4, 1, OLD, "log"),
                loose("back", "v", 1, 1, OLD, "l", "l", "l", "l")));
        assertEquals(1, even.exchanges().size());
        // two clashes that would feed each other: only one gets its exchange
        var both = EqualGrids.plan(List.of(shaped("v1", 1, 1, "v", 1, 0, null, "log"), shaped("l1", 1, 1, "l", 4, 1, OLD, "log"),
                shaped("l2", 1, 1, "l", 1, 0, null, "ore"), shaped("v2", 1, 1, "v", 4, 1, OLD, "ore")));
        assertTrue(both.exchanges().size() <= 1);
    }

    @Test
    void noExchangeInAGridAnotherRecipeUses() {
        var plan = EqualGrids.plan(List.of(shaped("v", 1, 1, "v", 1, 0, null, "iron"), shaped("l", 1, 1, "l", 1, 1, OLD, "iron"),
                loose("other", "dust", 1, 4, null, "v")));
        assertEquals(Left.NOTHING, plan.clashes().get(0).left());
        assertTrue(plan.exchanges().isEmpty());
    }

    @Test
    void twoLosersDoNotShareOneExchangeGrid() {
        var plan = EqualGrids.plan(List.of(shaped("v", 1, 1, "v", 1, 0, null, "iron"), shaped("l", 1, 1, "l", 1, 1, OLD, "iron"),
                shaped("m", 1, 1, "m", 1, 3, "1.12.2", "iron")));
        assertEquals(1, plan.exchanges().stream().filter(x -> x.from().item().equals("v")).count());
    }

    @Test
    void subtypesOfOneItemAreDifferentThings() {
        var plan = EqualGrids.plan(List.of(shaped("v", 1, 1, "v", 1, 0, null, "dye#1"), shaped("l", 1, 1, "l", 1, 1, OLD, "dye#2")));
        assertTrue(plan.clashes().isEmpty());
        var any = EqualGrids.plan(List.of(shaped("v", 1, 1, "v", 1, 0, null, "dye#1"), shaped("l", 1, 1, "l", 1, 1, OLD, "dye")));
        assertEquals(Left.OTHER_INGREDIENTS, any.clashes().get(0).left());
    }

    @Test
    void mirroredShapes() {
        Grid axe = shaped("v", 2, 1, "v", 1, 0, null, "iron", "stick");
        assertEquals(Left.EXCHANGE, EqualGrids.plan(List.of(axe, shaped("l", 2, 1, "l", 1, 1, OLD, "stick", "iron"))).clashes().get(0).left());
        // a recipe that only takes its drawn side does not reach the mirrored grid of the other
        Grid drawnOnly = grid("v", 2, 1, false, "v", 1, 0, null, "iron", "stick");
        assertEquals(Left.OTHER_INGREDIENTS, EqualGrids.plan(List.of(drawnOnly, shaped("l", 2, 1, "l", 1, 1, OLD, "stick", "iron"))).clashes().get(0).left());
        assertTrue(EqualGrids.plan(List.of(drawnOnly, grid("l", 2, 1, false, "l", 1, 1, OLD, "stick", "iron"))).clashes().isEmpty());
        assertTrue(EqualGrids.plan(List.of(axe, shaped("l", 1, 2, "l", 1, 1, OLD, "iron", "stick"))).clashes().isEmpty());
    }

    @Test
    void recipesWithoutAShape() {
        // the loose recipe takes the shape's grid too, and hides it; the other way round other arrangements are left
        assertEquals(Left.EXCHANGE, EqualGrids.plan(List.of(loose("v", "v", 1, 0, null, "a", "b"), shaped("l", 2, 1, "l", 1, 1, OLD, "b", "a"))).clashes().get(0).left());
        assertEquals(Left.OTHER_INGREDIENTS, EqualGrids.plan(List.of(shaped("v", 2, 1, "v", 1, 0, null, "b", "a"), loose("l", "l", 1, 1, OLD, "a", "b"))).clashes().get(0).left());
        // each ingredient is used once: "a|b" must leave the a to the other one
        assertEquals(1, EqualGrids.plan(List.of(loose("v", "v", 1, 0, null, "a|b", "a"), loose("l", "l", 1, 1, OLD, "a", "b"))).clashes().size());
        assertTrue(EqualGrids.plan(List.of(loose("v", "v", 1, 0, null, "a", "a"), loose("l", "l", 1, 1, OLD, "a", "b"))).clashes().isEmpty());
        assertTrue(EqualGrids.plan(List.of(loose("v", "v", 1, 0, null, "a"), loose("l", "l", 1, 1, OLD, "a", "a"))).clashes().isEmpty());
    }

    @Test
    void placeDecidesInsideATier() {
        Grid late = new Grid("late", 1, 1, true, List.of(cell("in")), key("x"), 1, 64, 1, 7, OLD);
        Grid early = new Grid("early", 1, 1, true, List.of(cell("in")), key("y"), 1, 64, 1, 3, OLD);
        assertArrayEquals(new int[] {1, 0}, EqualGrids.plan(List.of(late, early)).order());
    }
}
