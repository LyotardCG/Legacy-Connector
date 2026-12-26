package org.kylebeep.legacyconnector.v1_14_4.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

/** A 1.14 tag reads back what {@code tag.write(out)} wrote (Dungeon Crawl's model files), replacing what it held. */
class Nbt1144Test {
    private static DataInputStream written(Tag tag) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        tag.write(new DataOutputStream(bytes));
        return new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()));
    }

    @Test
    void aCompoundAndAListReadThemselves() throws Exception {
        ListTag list = new ListTag();
        list.add(IntTag.valueOf(7));
        CompoundTag model = new CompoundTag();
        model.putByte("width", (byte) 8);
        model.put("model", list);
        CompoundTag read = new CompoundTag();
        read.putInt("old", 1);
        Nbt1144.load(read, written(model), 0, NbtAccounter.unlimitedHeap());
        assertEquals(model, read);
        ListTag readList = new ListTag();
        readList.add(IntTag.valueOf(1));
        Nbt1144.load(readList, written(list), 0, NbtAccounter.unlimitedHeap());
        assertEquals(list, readList);
    }
}
