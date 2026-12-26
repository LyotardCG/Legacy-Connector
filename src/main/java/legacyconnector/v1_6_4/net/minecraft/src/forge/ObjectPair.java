package legacyconnector.v1_6_4.net.minecraft.src.forge;

/** Forge 1.x's pair of two values. */
public class ObjectPair {
    private Object value1;
    private Object value2;

    public ObjectPair(Object value1, Object value2) {
        this.value1 = value1;
        this.value2 = value2;
    }

    public Object getValue1() {
        return value1;
    }

    public Object getValue2() {
        return value2;
    }

    public void setValue1(Object value) {
        value1 = value;
    }

    public void setValue2(Object value) {
        value2 = value;
    }
}
