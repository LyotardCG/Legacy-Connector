package legacyconnector.v1_12_2.net.minecraft.util;

/** The value of a statistic: a number and, for a few, a progress object. */
public class TupleIntJsonSerializable {
    private int integerValue;
    private IJsonSerializable jsonSerializableValue;

    public int getIntegerValue() {
        return integerValue;
    }

    public void setIntegerValue(int value) {
        this.integerValue = value;
    }

    @SuppressWarnings("unchecked")
    public <T extends IJsonSerializable> T getJsonSerializableValue() {
        return (T) jsonSerializableValue;
    }

    public void setJsonSerializableValue(IJsonSerializable value) {
        this.jsonSerializableValue = value;
    }
}
