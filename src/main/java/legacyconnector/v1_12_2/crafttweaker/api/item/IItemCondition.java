package legacyconnector.v1_12_2.crafttweaker.api.item;

/** What {@code ingredient.only(...)} asks of a stack. */
public interface IItemCondition {
    boolean matches(IItemStack stack);
}
