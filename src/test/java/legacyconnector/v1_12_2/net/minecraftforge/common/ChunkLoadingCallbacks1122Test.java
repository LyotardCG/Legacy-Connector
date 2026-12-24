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
}
