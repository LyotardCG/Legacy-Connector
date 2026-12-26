package legacyconnector.v1_6_4;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_6_4.org.bouncycastle.util.Arrays;
import org.junit.jupiter.api.Test;

/** The values are what BouncyCastle 1.47's own class answers. */
class BouncyArraysTest {
    @Test
    void answersLikeTheLibrary() {
        assertTrue(Arrays.areEqual((int[]) null, (int[]) null));
        assertFalse(Arrays.areEqual(new int[0], null));
        assertTrue(Arrays.areEqual(new boolean[] {true, false}, new boolean[] {true, false}));
        assertNull(Arrays.clone((int[]) null));
        assertArrayEquals(new int[] {1, 2, 0}, Arrays.copyOf(new int[] {1, 2}, 3));
        assertArrayEquals(new int[] {2, 0}, Arrays.copyOfRange(new int[] {1, 2}, 1, 3));
        assertEquals(68096004, Arrays.hashCode(new int[] {1, 2, 3}));
        assertEquals(-198919, Arrays.hashCode(new byte[] {-1, 5}));
        assertEquals(0, Arrays.hashCode((byte[]) null));
    }
}
