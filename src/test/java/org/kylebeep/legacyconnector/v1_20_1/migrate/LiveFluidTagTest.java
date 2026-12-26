package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** A stack is stood in for by one stored compound: like the component, it is only ever replaced. */
class LiveFluidTagTest {
    private CompoundTag stored;

    private final class View {
        CompoundTag last = stored;

        LiveFluidTag tag() {
            return new LiveFluidTag(stored == null ? new CompoundTag() : stored.copy(), () -> {
                if (stored == last) return null;
                last = stored;
                return stored == null ? new CompoundTag() : stored.copy();
            }, t -> stored = last = t.copy());
        }
    }

    @Test
    void aWriteIntoTheTagReachesTheStack() {
        LiveFluidTag tag = new View().tag();
        assertFalse(tag.contains("Potion"));
        assertNull(stored, "asking for the tag gives the stack no data");
        tag.putString("Potion", "minecraft:swiftness");
        assertEquals("minecraft:swiftness", stored.getString("Potion"));
        tag.remove("Potion");
        assertTrue(stored.isEmpty());
    }

    @Test
    void aWriteIntoANestedCompoundReachesTheStack() {
        CompoundTag child = LiveFluidTag.child(new View().tag(), "Data");
        assertNotNull(stored.get("Data"));
        child.putInt("Level", 3);
        assertEquals(3, stored.getCompound("Data").getInt("Level"));
        LiveFluidTag.child(new View().tag(), "Data").getCompound("absent").putInt("x", 1);
        assertEquals(1, stored.getCompound("Data").size(), "an absent key's compound belongs to no tag");
    }

    @Test
    void twoTagsOfOneStackSeeEachOthersWrites() {
        LiveFluidTag first = new View().tag();
        LiveFluidTag second = new View().tag();
        first.putInt("a", 1);
        second.putInt("b", 2);
        assertEquals(1, stored.getInt("a"));
        assertEquals(2, stored.getInt("b"));
    }

    @Test
    void aCopyAlreadyTakenKeepsItsData() {
        LiveFluidTag tag = new View().tag();
        tag.putInt("a", 1);
        CompoundTag otherStack = stored;
        tag.putInt("a", 2);
        assertEquals(1, otherStack.getInt("a"));
        assertEquals(CompoundTag.class, tag.copy().getClass());
        assertEquals(tag, stored);
    }
}
