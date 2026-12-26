package legacyconnector.v1_12_2.net.minecraftforge.common;

import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Issue 501: a saved ticket names its mod by a string read back from the world's data, a different object from the id the mod registered its
 * callback under. The callbacks are found by the id's value, so the restored ticket reaches the mod instead of being released.
 */
class ChunkLoadingCallbacks1122Test {
    @Test
    void aCallbackIsFoundByAnEqualIdThatIsAnotherString() throws Exception {
        ForgeChunkManager.LoadingCallback callback = (tickets, world) -> {};
        ForgeChunkManager.setForcedChunkLoadingCallback("lc_test_mod", callback);
        Field f = ForgeChunkManager.class.getDeclaredField("CALLBACKS");
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, ForgeChunkManager.LoadingCallback> callbacks = (Map<String, ForgeChunkManager.LoadingCallback>) f.get(null);
        String readBack = new String("lc_test_mod".toCharArray()); // as a string read from NBT
        assertSame(callback, callbacks.get(readBack));
        callbacks.remove("lc_test_mod");
    }

    /** The mod's own tickets and those of players are handed over apart, each through its ordered callback, and the plain one gets what is kept. */
    @Test
    void ticketsOfPlayersGoThroughTheirOwnCallback() {
        var own = new ForgeChunkManager.Ticket("m", ForgeChunkManager.Type.NORMAL, null, null);
        var ann = new ForgeChunkManager.Ticket("m", ForgeChunkManager.Type.NORMAL, null, "ann");
        var bob = new ForgeChunkManager.Ticket("m", ForgeChunkManager.Type.NORMAL, null, "bob");
        java.util.List<Object> seen = new java.util.ArrayList<>();
        class Both implements ForgeChunkManager.OrderedLoadingCallback, ForgeChunkManager.PlayerOrderedLoadingCallback {
            @Override
            public java.util.List<ForgeChunkManager.Ticket> ticketsLoaded(java.util.List<ForgeChunkManager.Ticket> tickets,
                    legacyconnector.v1_12_2.net.minecraft.world.World world, int max) {
                seen.add("own " + tickets.size());
                return tickets;
            }

            @Override
            public com.google.common.collect.ListMultimap<String, ForgeChunkManager.Ticket> playerTicketsLoaded(
                    com.google.common.collect.ListMultimap<String, ForgeChunkManager.Ticket> tickets, legacyconnector.v1_12_2.net.minecraft.world.World world) {
                seen.add("players " + new java.util.TreeSet<>(tickets.keySet()));
                tickets.removeAll("bob");
                return tickets;
            }

            @Override
            public void ticketsLoaded(java.util.List<ForgeChunkManager.Ticket> tickets, legacyconnector.v1_12_2.net.minecraft.world.World world) {
                seen.addAll(tickets);
            }
        }
        ForgeChunkManager.hand(new Both(), java.util.List.of(ann, own, bob), null, 10);
        org.junit.jupiter.api.Assertions.assertEquals(java.util.List.of("own 1", own, "players [ann, bob]", ann), seen);
    }
}
