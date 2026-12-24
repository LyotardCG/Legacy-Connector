package org.kylepitcock.legacyconnector.core.crossversion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A 1.12.2 hook calling a game member that the 1.7.10 object it holds lacks (Incorporeal's corporea inhibitor asking the 1.7.10 spark for
 * {@code getPosition()} and {@code world}): the call reaches the object's 1.12.2 view.
 */
class CrossCallsViewTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        HybridViewTest.bootstrap();
    }

    /** 1.12.2 caller, 1.7.10 target, in the kind's upper bits as the loader writes them. */
    private static final int FROM_1122_TO_1710 = 2 << 8 | 1 << 12;

    @Test
    void aMethodOnlyTheCallersVersionHasIsCalledOnTheView() throws Throwable {
        var tile = new HybridViewTest.AddonTile();
        tile.xCoord = 3;
        tile.yCoord = 4;
        tile.zCoord = 5;
        var site = CrossCalls.link(MethodHandles.lookup(), "cross",
                MethodType.methodType(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.class, HybridViewTest.AddonTile.class),
                HybridViewTest.AddonTile.class.getName().replace('.', '/'), "getPos", CrossCalls.VIRTUAL | FROM_1122_TO_1710);
        Object pos = site.dynamicInvoker().invoke(tile);
        assertInstanceOf(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.class, pos);
    }

    @Test
    void aMemberNeitherVersionHasStillFails() throws Throwable {
        var site = CrossCalls.link(MethodHandles.lookup(), "cross", MethodType.methodType(int.class, HybridViewTest.AddonTile.class),
                HybridViewTest.AddonTile.class.getName().replace('.', '/'), "noSuchMember", CrossCalls.VIRTUAL | FROM_1122_TO_1710);
        assertThrows(NoSuchMethodError.class, () -> {
            int ignored = (int) site.dynamicInvoker().invoke(new HybridViewTest.AddonTile());
        });
    }

    @Test
    void aFieldOnlyTheCallersVersionHasIsReadFromTheView() throws Throwable {
        var site = CrossCalls.link(MethodHandles.lookup(), "cross",
                MethodType.methodType(legacyconnector.v1_12_2.net.minecraft.world.World.class, HybridViewTest.AddonTile.class),
                HybridViewTest.AddonTile.class.getName().replace('.', '/'), "world", CrossCalls.GET_FIELD | FROM_1122_TO_1710);
        // a tile in no world: the view's world is null, read without error
        assertEquals(null, site.dynamicInvoker().invoke(new HybridViewTest.AddonTile()));
    }

    /** A mod's own interface both versions' code uses (1.7.10 Botania's corporea spark, also used by 1.12.2 add-ons). */
    interface ModSpark {}

    @SuppressWarnings("unused")
    static java.util.List<ModSpark> sparks(java.util.List<ModSpark> live, java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> stacks,
            java.util.List<String> names) {
        return live;
    }

    @Test
    void aListOfAModsOwnTypeIsPassedLiveAndAListOfGameObjectsIsConverted() throws Exception {
        var m = CrossCallsViewTest.class.getDeclaredMethod("sparks", java.util.List.class, java.util.List.class, java.util.List.class);
        var params = m.getGenericParameterTypes();
        org.junit.jupiter.api.Assertions.assertTrue(CrossCalls.shared(params[0]), "the hook removes sparks from the caller's own list");
        org.junit.jupiter.api.Assertions.assertFalse(CrossCalls.shared(params[1]), "game objects still get the other version's views");
        org.junit.jupiter.api.Assertions.assertFalse(CrossCalls.shared(params[2]));
        org.junit.jupiter.api.Assertions.assertTrue(CrossCalls.shared(m.getGenericReturnType()));
    }
}
