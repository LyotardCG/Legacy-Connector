package legacyconnector.v1_12_2.net.minecraft.util;

/** 1.8's map marker: icon, x, y and direction, a byte each (1.9 made it {@code MapDecoration}). The getters had no names. */
public class Vec4b {
    private final byte type;
    private final byte x;
    private final byte y;
    private final byte rotation;

    public Vec4b(byte type, byte x, byte y, byte rotation) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.rotation = rotation;
    }

    public Vec4b(Vec4b other) {
        this(other.type, other.x, other.y, other.rotation);
    }

    public byte func_176110_a() {
        return type;
    }

    public byte func_176112_b() {
        return x;
    }

    public byte func_176113_c() {
        return y;
    }

    public byte func_176111_d() {
        return rotation;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof Vec4b v && type == v.type && x == v.x && y == v.y && rotation == v.rotation;
    }

    @Override
    public int hashCode() {
        return ((type * 31 + x) * 31 + y) * 31 + rotation;
    }
}
