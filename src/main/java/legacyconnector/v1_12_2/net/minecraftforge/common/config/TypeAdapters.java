package legacyconnector.v1_12_2.net.minecraftforge.common.config;

import java.lang.reflect.Array;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Forge's type adapters, one per field type a config can hold (constants without bodies, so the declared methods are found by reflection).
 * Whole numbers and characters are stored as integers, fractions as doubles.
 */
public enum TypeAdapters implements ITypeAdapter {
    bool(Property.Type.BOOLEAN, boolean.class, Kind.BOOL), boolA(Property.Type.BOOLEAN, boolean[].class, Kind.BOOL),
    Bool(Property.Type.BOOLEAN, Boolean.class, Kind.BOOL), BoolA(Property.Type.BOOLEAN, Boolean[].class, Kind.BOOL),
    flt(Property.Type.DOUBLE, float.class, Kind.FLOAT), fltA(Property.Type.DOUBLE, float[].class, Kind.FLOAT),
    Flt(Property.Type.DOUBLE, Float.class, Kind.FLOAT), FltA(Property.Type.DOUBLE, Float[].class, Kind.FLOAT),
    dbl(Property.Type.DOUBLE, double.class, Kind.DOUBLE), dblA(Property.Type.DOUBLE, double[].class, Kind.DOUBLE),
    Dbl(Property.Type.DOUBLE, Double.class, Kind.DOUBLE), DblA(Property.Type.DOUBLE, Double[].class, Kind.DOUBLE),
    byt(Property.Type.INTEGER, byte.class, Kind.BYTE), bytA(Property.Type.INTEGER, byte[].class, Kind.BYTE),
    Byt(Property.Type.INTEGER, Byte.class, Kind.BYTE), BytA(Property.Type.INTEGER, Byte[].class, Kind.BYTE),
    chr(Property.Type.INTEGER, char.class, Kind.CHAR), chrA(Property.Type.INTEGER, char[].class, Kind.CHAR),
    Chr(Property.Type.INTEGER, Character.class, Kind.CHAR), ChrA(Property.Type.INTEGER, Character[].class, Kind.CHAR),
    shrt(Property.Type.INTEGER, short.class, Kind.SHORT), shrtA(Property.Type.INTEGER, short[].class, Kind.SHORT),
    Shrt(Property.Type.INTEGER, Short.class, Kind.SHORT), ShrtA(Property.Type.INTEGER, Short[].class, Kind.SHORT),
    int_(Property.Type.INTEGER, int.class, Kind.INT), intA(Property.Type.INTEGER, int[].class, Kind.INT),
    Int(Property.Type.INTEGER, Integer.class, Kind.INT), IntA(Property.Type.INTEGER, Integer[].class, Kind.INT),
    // Forge had none for long and refused such a field; the layer has always read them, so they keep working
    lng(Property.Type.INTEGER, long.class, Kind.LONG), lngA(Property.Type.INTEGER, long[].class, Kind.LONG),
    Lng(Property.Type.INTEGER, Long.class, Kind.LONG), LngA(Property.Type.INTEGER, Long[].class, Kind.LONG),
    Str(Property.Type.STRING, String.class, Kind.STRING), /** The name this layer used first. */ str(Property.Type.STRING, String.class, Kind.STRING),
    StrA(Property.Type.STRING, String[].class, Kind.STRING);

    /** How one value is written into a property, and read from a list entry's text. */
    private enum Kind {
        BOOL(v -> v.toString(), s -> Boolean.parseBoolean(s)),
        INT(v -> v.toString(), s -> integer(s)),
        BYTE(v -> v.toString(), s -> (byte) integer(s)),
        SHORT(v -> v.toString(), s -> (short) integer(s)),
        CHAR(v -> Integer.toString((Character) v), s -> (char) integer(s)),
        LONG(v -> v.toString(), s -> Long.parseLong(s.trim())),
        FLOAT(v -> Double.toString((Float) v), s -> (float) Double.parseDouble(s.trim())),
        DOUBLE(v -> v.toString(), s -> Double.parseDouble(s.trim())),
        STRING(v -> (String) v, s -> s);

        final Function<Object, String> write;
        final Function<String, Object> read;

        Kind(Function<Object, String> write, Function<String, Object> read) {
            this.write = write;
            this.read = read;
        }

        private static int integer(String s) {
            return Integer.parseInt(s.trim());
        }
    }

    private static final Map<Class<?>, TypeAdapters> BY_TYPE = new HashMap<>();

    static {
        for (TypeAdapters a : values()) BY_TYPE.putIfAbsent(a.fieldType, a);
    }

    private final Property.Type type;
    private final Class<?> fieldType;
    private final Kind kind;

    TypeAdapters(Property.Type type, Class<?> fieldType, Kind kind) {
        this.type = type;
        this.fieldType = fieldType;
        this.kind = kind;
    }

    @Override
    public Property.Type getType() {
        return type;
    }

    @Override
    public boolean isArrayAdapter() {
        return fieldType.isArray();
    }

    @Override
    public void setDefaultValue(Property property, Object value) {
        if (isArrayAdapter()) property.setDefaultValues(texts(value));
        else property.setDefaultValue(value == null ? null : kind.write.apply(value));
    }

    @Override
    public void setValue(Property property, Object value) {
        if (isArrayAdapter()) property.setValues(texts(value));
        else property.setValue(value == null ? null : kind.write.apply(value));
    }

    @Override
    public Object getValue(Property property) {
        if (!isArrayAdapter()) {
            return switch (kind) {
                case BOOL -> property.getBoolean();
                case INT -> property.getInt();
                case BYTE -> (byte) property.getInt();
                case SHORT -> (short) property.getInt();
                case CHAR -> (char) property.getInt();
                case LONG -> property.getLong();
                case FLOAT -> (float) property.getDouble();
                case DOUBLE -> property.getDouble();
                case STRING -> property.getString();
            };
        }
        if (kind == Kind.STRING) return property.getStringList();
        // entries that are no number are left out, as Property's own lists do
        java.util.List<Object> read = new java.util.ArrayList<>();
        for (String s : property.getStringList()) {
            try {
                read.add(kind.read.apply(s.trim()));
            } catch (NumberFormatException e) {
                // left out
            }
        }
        Object out = Array.newInstance(fieldType.getComponentType(), read.size());
        for (int i = 0; i < read.size(); i++) Array.set(out, i, read.get(i));
        return out;
    }

    private String[] texts(Object array) {
        // Forge took no array for an empty one with characters only and failed for the other types; empty is the harmless answer
        if (array == null) return new String[0];
        String[] out = new String[Array.getLength(array)];
        for (int i = 0; i < out.length; i++) {
            Object v = Array.get(array, i);
            out[i] = v == null ? kind == Kind.CHAR ? "0" : null : kind.write.apply(v);
        }
        return out;
    }

    /** The types a config holds by itself. */
    static java.util.Set<Class<?>> mcc$types() {
        return BY_TYPE.keySet();
    }

    /** The layer's older question, with its four constants: arrays by what they hold, anything it does not know as text. */
    @Deprecated
    static TypeAdapters of(Class<?> t) {
        while (t.isArray()) t = t.getComponentType();
        if (t == boolean.class || t == Boolean.class) return bool;
        if (t == int.class || t == Integer.class || t == long.class || t == Long.class || t == short.class || t == Short.class
                || t == byte.class || t == Byte.class) return int_;
        if (t == float.class || t == Float.class || t == double.class || t == Double.class) return dbl;
        return str;
    }

    /** The adapter of a field type, null when a config cannot hold it by itself. */
    static TypeAdapters mcc$forType(java.lang.reflect.Type type) {
        return type instanceof Class<?> c ? BY_TYPE.get(c) : null;
    }
}
