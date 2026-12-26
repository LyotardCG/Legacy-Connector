package legacyconnector.v1_12_2.crafttweaker.api.item;

import java.util.List;
import legacyconnector.v1_12_2.crafttweaker.CraftTweakerAPI;
import legacyconnector.v1_12_2.crafttweaker.api.enchantments.IEnchantment;
import legacyconnector.v1_12_2.crafttweaker.api.liquid.ILiquidStack;
import legacyconnector.v1_12_2.crafttweaker.api.oredict.IOreDictEntry;

/**
 * CraftTweaker 4's item stack. The members whose signatures name script data ({@code IData}), blocks, worlds, players or entities of CraftTweaker
 * are not here; their types are not part of the shim.
 */
public interface IItemStack extends IIngredient {
    /** False here, with a line in the log: an implementation answers for itself. */
    default boolean isItemBlock() {
        CraftTweakerAPI.logError("Class " + getClass().getCanonicalName() + " doesn't override IItemStack::isItemBlock!");
        return false;
    }

    String getName();
    String getDisplayName();
    void setDisplayName(String name);
    int getMaxStackSize();
    void setMaxStackSize(int amount);
    float getBlockHardness();
    void setBlockHardness(float hardness);
    int getDamage();
    int getMaxDamage();
    void setMaxDamage(int damage);
    int getMetadata();
    boolean getHasSubtypes();
    boolean isEmpty();
    boolean hasTag();

    /** The liquid in the item, null for none. */
    ILiquidStack getLiquid();

    WeightedItemStack percent(float chance);
    WeightedItemStack weight(float chance);
    IIngredient anyDamage();
    IItemStack withDamage(int damage);
    IItemStack withAmount(int amount);
    /** The same item in any quantity: {@link #matches(IItemStack)} does not look at the count. */
    IItemStack anyAmount();
    IItemStack withEmptyTag();
    IItemStack withDisplayName(String name);
    IItemStack withLore(String[] lore);
    IItemStack splitStack(int amount);

    List<IOreDictEntry> getOres();
    List<String> getToolClasses();
    int getItemEnchantability();
    IItemStack getContainerItem();
    boolean hasContainerItem();
    boolean isBeaconPayment();
    int getRepairCost();
    void setRepairCost(int cost);
    boolean isOnItemFrame();
    boolean isItemEnchanted();
    boolean isItemDamaged();
    boolean isDamageable();
    boolean isStackable();
    List<IEnchantment> getEnchantments();
    boolean isItemEnchantable();
    boolean hasEffect();
    boolean hasDisplayName();
    void clearCustomName();
    int getItemBurnTime();
    boolean showsDurabilityBar();
    boolean hasCustomEntity();

    @Override
    default IItemStack amount(int amount) {
        return withAmount(amount);
    }

    @Override
    default List<IItemStack> getItems() {
        return List.of(this);
    }

    @Override
    default IIngredient marked(String mark) {
        return IngredientItem.mcc$marked(this, mark);
    }

    @Override
    default IIngredient only(IItemCondition condition) {
        return IngredientItem.mcc$only(this, condition);
    }

    @Override
    default IIngredient transformNew(IItemTransformerNew transformer) {
        return IngredientItem.mcc$transformNew(this, transformer);
    }

    // IIngredient's defaults ask getItems(), which is this stack itself
    @Override boolean matches(IItemStack item);
    @Override boolean matchesExact(IItemStack item);

    /** Only an ingredient that stands for exactly one item can be contained in a stack. */
    @Override
    default boolean contains(IIngredient ingredient) {
        if (ingredient == null) return false;
        List<IItemStack> items = ingredient.getItems();
        return items != null && items.size() == 1 && matches(items.get(0));
    }
}
