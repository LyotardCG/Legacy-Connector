package legacyconnector.v1_7_10.net.minecraft.nbt;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The 1.7.10 textual NBT grammar, looser than the modern TagParser (HeroPack equipment such as {AmmoType:pack:bullet}). */
class JsonToNBT1710Test {
    private static NBTTagCompound parse(String text) throws NBTException {
        return (NBTTagCompound) JsonToNBT.func_150315_a(text);
    }

    @Test
    void anUnquotedValueRunsToTheNextCommaColonsIncluded() throws NBTException {
        NBTTagCompound tag = parse("{AmmoType:pack:bullet, Count:3}");
        assertEquals("pack:bullet", tag.getString("AmmoType"));
        assertEquals(3, tag.getInteger("Count"));
    }

    @Test
    void valuesAreTypedBySuffix() throws NBTException {
        NBTTagCompound tag = parse("{b:1b,s:2s,l:3L,f:1.5f,d:2d,i:7,x:0.25,t:true,n:false,w:hello world}");
        assertEquals(1, tag.getByte("b"));
        assertEquals(2, tag.getShort("s"));
        assertEquals(3L, tag.getLong("l"));
        assertEquals(1.5f, tag.getFloat("f"));
        assertEquals(2d, tag.getDouble("d"));
        assertEquals(7, tag.getInteger("i"));
        assertEquals(0.25d, tag.getDouble("x"));
        assertEquals(1, tag.getByte("t"));
        assertEquals(0, tag.getByte("n"));
        assertEquals("hello world", tag.getString("w"));
    }

    @Test
    void nestedCompoundsListsQuotesAndIntArrays() throws NBTException {
        NBTTagCompound tag = parse("{display:{Name:\"A, \\\"b\\\"\"},ench:[{id:16s,lvl:5s},{id:20s,lvl:2s}],Lore:[\"one\",\"two\"],ids:[1,2,3]}");
        assertEquals("A, \"b\"", tag.getCompoundTag("display").getString("Name"));
        NBTTagList ench = tag.getTagList("ench", 10);
        assertEquals(2, ench.tagCount());
        assertEquals(20, ench.getCompoundTagAt(1).getShort("id"));
        NBTTagList lore = tag.getTagList("Lore", 8);
        assertEquals("two", lore.getStringTagAt(1));
        assertArrayEquals(new int[] {1, 2, 3}, tag.getIntArray("ids"));
    }

    @Test
    void unbalancedTextIsRejected() {
        assertThrows(NBTException.class, () -> parse("{a:{b:1}"));
        assertThrows(NBTException.class, () -> parse("{a:1}{b:2}"));
        NBTException e = assertThrows(NBTException.class, () -> parse("{a:\"open}"));
        assertTrue(e.getMessage().contains("quotation"), e.getMessage());
    }

    @Test
    void aTagPrintsItselfAsIn1710AndIsReadAgain() throws Exception {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("id", (short) 322);
        assertEquals("{id:322s,}", tag.toString());
        NBTTagList lore = new NBTTagList();
        lore.appendTag(new NBTTagString("a, b: c"));
        lore.appendTag(new NBTTagString("d"));
        assertEquals("[0:\"a, b: c\",1:\"d\",]", lore.toString());
        assertEquals("[]", new NBTTagList().toString());
        assertEquals("[1,2,]", new NBTTagIntArray(new int[] {1, 2}).toString());
        assertEquals("[3 bytes]", new NBTTagByteArray(new byte[3]).toString());
        tag.setTag("Lore", lore);
        tag.setByte("Count", (byte) 3);
        tag.setLong("time", 5L);
        tag.setDouble("d", 1.5D);
        assertEquals(tag, JsonToNBT.func_150315_a(tag.toString()));
        tag.setString("mcc:item", "minecraft:golden_apple");
        assertTrue(!tag.toString().contains("mcc"), "the layer's own keys stay out of the text");
    }
}
