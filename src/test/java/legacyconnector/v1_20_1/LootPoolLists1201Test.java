package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A mod of 1.17 or older adds to a loot pool's own list, as Forge's patched pool allowed. */
class LootPoolLists1201Test {
    static final class Pool {
        private final List<String> conditions = List.of("a");
    }

    @Test
    @SuppressWarnings("unchecked")
    void theListReadIsThePoolsAndChangeable() throws Exception {
        Pool pool = new Pool();
        var field = Pool.class.getDeclaredField("conditions");
        field.setAccessible(true);
        List<Object> read = (List<Object>) LootPoolArrays1201.changeable(field, pool, (List<?>) field.get(pool));
        read.add("b");
        assertEquals(List.of("a", "b"), field.get(pool));
        assertSame(read, LootPoolArrays1201.changeable(field, pool, (List<?>) field.get(pool)), "one copy only");
    }
}
