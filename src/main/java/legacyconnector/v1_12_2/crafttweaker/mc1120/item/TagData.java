package legacyconnector.v1_12_2.crafttweaker.mc1120.item;

import java.util.HashMap;
import java.util.Map;
import java.util.StringJoiner;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTBase;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTPrimitive;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagByteArray;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagIntArray;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagString;

/** What CraftTweaker 4 did with a stack's tag as script data, straight on the tag: how it is written, and whether one tag holds another. */
final class TagData {
    private static final int BYTE = 1, SHORT = 2, INT = 3, LONG = 4, FLOAT = 5, INT_ARRAY = 11;

    private TagData() {}

    /** Whether {@code mine} has everything of {@code theirs}; what only {@code mine} has does not matter. */
    static boolean contains(NBTBase mine, NBTBase theirs) {
        if (mine instanceof NBTTagCompound map) {
            if (theirs instanceof NBTTagString key) return map.hasKey(key.getString());
            if (!(theirs instanceof NBTTagCompound wanted)) return false;
            for (String key : wanted.getKeySet()) {
                if (!map.hasKey(key) || !contains(map.getTag(key), wanted.getTag(key))) return false;
            }
            return true;
        }
        if (mine instanceof NBTTagList list) {
            if (theirs instanceof NBTTagList wanted && containsAll(list, wanted)) return true;
            for (int i = 0; i < list.tagCount(); i++) if (contains(list.get(i), theirs)) return true;
            return false;
        }
        if (mine instanceof NBTTagString text) return text.getString().equals(plain(theirs));
        if (mine instanceof NBTPrimitive number) {
            // a text is read as a number, what is none counts as 0; the original threw for lists and maps, which no two tags of one item should reach
            if (theirs instanceof NBTPrimitive other) return same(number, other.getLong(), other.getDouble());
            if (theirs instanceof NBTTagString text) {
                double value;
                try { value = Double.parseDouble(text.getString()); }
                catch (NumberFormatException e) { value = 0; }
                return same(number, (long) value, value);
            }
            return false;
        }
        return mine.equals(theirs);
    }

    private static boolean containsAll(NBTTagList list, NBTTagList wanted) {
        next:
        for (int i = 0; i < wanted.tagCount(); i++) {
            for (int j = 0; j < list.tagCount(); j++) if (contains(list.get(j), wanted.get(i))) continue next;
            return false;
        }
        return true;
    }

    /** The other value as the own type, as the original compared. */
    private static boolean same(NBTPrimitive own, long whole, double value) {
        return switch (own.getId()) {
            case BYTE -> own.getByte() == (byte) whole;
            case SHORT -> own.getShort() == (short) whole;
            case INT -> own.getInt() == (int) whole;
            case LONG -> own.getLong() == whole;
            case FLOAT -> own.getFloat() == (float) value;
            default -> own.getDouble() == value;
        };
    }

    /** A tag the way a script writes it: {@code {display: {Name: "x"}, ench: [{lvl: 1 as short}]}}. */
    static String text(NBTBase tag) {
        if (tag instanceof NBTTagString s) return quote(s.getString());
        String plain = plain(tag);
        return switch (tag.getId()) {
            case BYTE -> plain + " as byte";
            case SHORT -> plain + " as short";
            case LONG -> plain + " as long";
            case FLOAT -> plain + " as float";
            case INT_ARRAY -> plain + " as int[]";
            default -> plain;
        };
    }

    private static String plain(NBTBase tag) {
        if (tag instanceof NBTTagString s) return s.getString();
        if (tag instanceof NBTTagCompound map) {
            // the converter put the entries in a HashMap: its order is the one scripts were copied with
            Map<String, NBTBase> entries = new HashMap<>();
            for (String key : map.getKeySet()) entries.put(key, map.getTag(key));
            StringJoiner out = new StringJoiner(", ", "{", "}");
            entries.forEach((key, value) -> out.add((identifier(key) ? key : "\"" + key + "\"") + ": " + text(value)));
            return out.toString();
        }
        if (tag instanceof NBTTagList list) {
            StringJoiner out = new StringJoiner(", ", "[", "]");
            for (int i = 0; i < list.tagCount(); i++) out.add(text(list.get(i)));
            return out.toString();
        }
        if (tag instanceof NBTTagIntArray array) {
            StringJoiner out = new StringJoiner(", ", "[", "]");
            for (int value : array.getIntArray()) out.add(Integer.toString(value));
            return out.toString();
        }
        if (tag instanceof NBTTagByteArray array) { // the original wrote the suffix twice, which no script can read
            StringJoiner out = new StringJoiner(", ", "[", "] as byte[]");
            for (byte value : array.getByteArray()) out.add(Byte.toString(value));
            return out.toString();
        }
        if (tag instanceof NBTPrimitive number) {
            return switch (number.getId()) {
                case BYTE -> Byte.toString(number.getByte());
                case SHORT -> Short.toString(number.getShort());
                case INT -> Integer.toString(number.getInt());
                case LONG -> Long.toString(number.getLong());
                case FLOAT -> Float.toString(number.getFloat());
                default -> Double.toString(number.getDouble());
            };
        }
        return String.valueOf(tag); // a long array: script data had no form for it (the original threw)
    }

    private static boolean identifier(String key) {
        if (key.isEmpty() || !Character.isJavaIdentifierStart(key.charAt(0))) return false;
        for (int i = 1; i < key.length(); i++) if (!Character.isJavaIdentifierPart(key.charAt(i))) return false;
        return true;
    }

    private static String quote(String text) {
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
