package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import org.junit.jupiter.api.Test;

/** What a mod's object could not read is not lost with the next save. */
class UnreadDataTest {
    private int held;
    private boolean broken = true;

    private void read(Tag tag) {
        if (broken) {
            held = 1;
            throw new IllegalStateException("cannot read this");
        }
        held = ((IntTag) tag).getAsInt();
    }

    private Tag write() {
        return IntTag.valueOf(held);
    }

    @Test
    void theDataStaysUntilTheObjectHoldsSomethingNew() {
        var unread = new UnreadData();
        Tag saved = IntTag.valueOf(12);
        assertNotNull(unread.read("bag", saved, () -> read(saved), this::write));
        assertEquals(saved, unread.write("bag", this::write));
        assertEquals(saved, unread.write("bag", () -> {
            throw new IllegalStateException("cannot save either");
        }));
        held = 5;
        assertEquals(IntTag.valueOf(5), unread.write("bag", this::write));
        held = 1;
        assertEquals(IntTag.valueOf(1), unread.write("bag", this::write), "the old data is gone for good now");
    }

    @Test
    void readAgainItIsForgotten() {
        var unread = new UnreadData();
        Tag saved = IntTag.valueOf(12);
        unread.read("bag", saved, () -> read(saved), this::write);
        broken = false;
        assertNull(unread.read("bag", IntTag.valueOf(1), () -> read(IntTag.valueOf(1)), this::write));
        assertEquals(IntTag.valueOf(1), unread.write("bag", this::write));
    }

    private Tag cannot() {
        throw new IllegalStateException("cannot save yet");
    }

    /** What it writes the first time it can is no news: it may be the little it has held since it failed. */
    @Test
    void oneThatCannotSaveAtFirstKeepsItsDataToo() {
        var unread = new UnreadData();
        Tag saved = IntTag.valueOf(12);
        unread.read("bag", saved, () -> read(saved), this::cannot);
        assertEquals(saved, unread.write("bag", this::cannot));
        assertEquals(saved, unread.write("bag", this::write));
        assertEquals(saved, unread.write("bag", this::write));
        held = 5;
        assertEquals(IntTag.valueOf(5), unread.write("bag", this::write));
    }

    @Test
    void inASharedTagToo() throws Exception {
        var unread = new UnreadData();
        CompoundTag tag = TagParser.parseTag("{Mana:12,Health:20f}");
        assertNotNull(unread.readShared("mana", tag, t -> read(t.get("Mana")), t -> cannot()));
        CompoundTag out = TagParser.parseTag("{Health:3f}");
        unread.writeShared("mana", out, t -> t.put("Mana", write()));
        assertEquals(TagParser.parseTag("{Mana:12,Health:3f}"), out);
        held = 7;
        unread.writeShared("mana", out, t -> t.put("Mana", write()));
        assertEquals(7, out.getInt("Mana"));
    }

    /** Saved and loaded again and again while it can do neither; other objects' keys that are gone since stay gone. */
    @Test
    void inASharedTagOneThatNeverSavesKeepsItsDataOverRestarts() throws Exception {
        CompoundTag tag = TagParser.parseTag("{Mana:12,Name:'old',Health:20f}");
        for (int start = 0; start < 3; start++) {
            var unread = new UnreadData();
            assertNotNull(unread.readShared("mana", tag, t -> read(t.get("Mana")), t -> cannot()));
            tag = TagParser.parseTag("{Health:3f}");
            unread.writeShared("mana", tag, t -> cannot());
            assertNull(tag.get("Mana"));
            assertNull(tag.get("Name"));
            assertEquals(3, tag.getFloat("Health"));
        }
        broken = false; // the mod was mended
        var unread = new UnreadData();
        assertNull(unread.readShared("mana", tag, t -> read(t.get("Mana")), t -> t.put("Mana", write())));
        assertEquals(12, held);
        CompoundTag out = TagParser.parseTag("{Health:3f}");
        unread.writeShared("mana", out, t -> t.put("Mana", write()));
        assertEquals(TagParser.parseTag("{Mana:12,Health:3f}"), out);
    }

    @Test
    void loadedFromDataWithoutItTheOldOneIsForgotten() {
        var unread = new UnreadData();
        Tag saved = IntTag.valueOf(12);
        unread.read("bag", saved, () -> read(saved), this::write);
        unread.forget("bag");
        assertEquals(IntTag.valueOf(1), unread.write("bag", this::write));
    }

    /** The old extended properties: several objects, one tag. */
    @Test
    void inASharedTagOnlyItsOwnKeysArePutBack() throws Exception {
        var unread = new UnreadData();
        CompoundTag tag = TagParser.parseTag("{Mana:12,Health:20f}");
        assertNotNull(unread.readShared("mana", tag, t -> read(t.get("Mana")), t -> t.put("Mana", write())));
        CompoundTag out = TagParser.parseTag("{Health:3f}");
        unread.writeShared("mana", out, t -> t.put("Mana", write()));
        assertEquals(TagParser.parseTag("{Mana:12,Health:3f}"), out);
        held = 7;
        unread.writeShared("mana", out, t -> t.put("Mana", write()));
        assertEquals(7, out.getInt("Mana"));
    }
}
