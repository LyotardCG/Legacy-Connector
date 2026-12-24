package legacyconnector.v1_12_2.net.minecraft.block.properties;

public abstract class PropertyHelper<T extends Comparable<T>> implements IProperty<T> {
    private final Class<T> valueClass;
    private final String name;

    protected PropertyHelper(String name, Class<T> valueClass) {
        this.valueClass = valueClass;
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Class<T> getValueClass() {
        return valueClass;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + ":" + name;
    }

    /**
     * As 1.12's PropertyHelper (and PropertyEnum/PropertyInteger): two properties of one value class and name are the same property, with the
     * same allowed values. A mod that declares its own {@code PropertyBool.create("snowy")} beside the one its state container holds
     * (TConstruct's slime grass: withProperty(SNOWY, false) on a container built from BlockGrass.SNOWY) relies on it.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PropertyHelper<?> other)) return false;
        return valueClass.equals(other.valueClass) && name.equals(other.name) && getAllowedValues().equals(other.getAllowedValues());
    }

    @Override
    public int hashCode() {
        return 31 * valueClass.hashCode() + name.hashCode();
    }
}
