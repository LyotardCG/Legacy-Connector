package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

/**
 * A mod that wraps a computed Guava memoizer's {@code delegate} (Create's weathering copper map) reads a supplier of the value through
 * {@link Early1201#fieldGet}, as Guava 31 let it, and the memoizer then answers the wrapper's value.
 */
class MemoizerDelegate1201Test {
    @Test
    @SuppressWarnings("unchecked")
    void aComputedMemoizerHandsOutItsValue() throws Exception {
        Supplier<String> memo = Suppliers.memoize(() -> "copper");
        assertEquals("copper", memo.get());
        Field delegate = memo.getClass().getDeclaredField("delegate");
        delegate.setAccessible(true);
        Supplier<String> original = (Supplier<String>) Early1201.fieldGet(delegate, memo);
        Supplier<String> wrapped = () -> original.get() + "+waxed";
        Early1201.fieldSet(delegate, memo, wrapped);
        assertEquals("copper+waxed", memo.get());
    }
}
