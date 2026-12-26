package legacyconnector.v1_12_2.crafttweaker.api.item;

import java.util.List;
import legacyconnector.v1_12_2.crafttweaker.api.enchantments.IEnchantment;
import legacyconnector.v1_12_2.crafttweaker.api.liquid.ILiquidStack;
import legacyconnector.v1_12_2.crafttweaker.api.oredict.IOreDictEntry;

/** What {@link IngredientOr#applyNewTransform} answers when nothing was transformed. Callers compare with {@link #INSTANCE}; every question to it throws. */
public final class ItemStackUnknown implements IItemStack {
    public static final ItemStackUnknown INSTANCE = new ItemStackUnknown();

    private ItemStackUnknown() {}

    private static IllegalStateException internal() {
        return new IllegalStateException("ItemStackUnknown is only supposed to be used internally!");
    }

    @Override public boolean isItemBlock() { throw internal(); }
    @Override public Object getInternal() { throw internal(); }
    @Override public int getAmount() { throw internal(); }
    @Override public List<IItemStack> getItems() { throw internal(); }
    @Override public IItemStack[] getItemArray() { throw internal(); }
    @Override public List<ILiquidStack> getLiquids() { throw internal(); }
    @Override public String getMark() { throw internal(); }
    @Override public IIngredient marked(String mark) { throw internal(); }
    @Override public IIngredient or(IIngredient other) { throw internal(); }
    @Override public IIngredient only(IItemCondition condition) { throw internal(); }
    @Override public IIngredient transformNew(IItemTransformerNew transformer) { throw internal(); }
    @Override public IItemStack amount(int amount) { throw internal(); }
    @Override public boolean matches(IItemStack item) { throw internal(); }
    @Override public boolean matchesExact(IItemStack item) { throw internal(); }
    @Override public boolean matches(ILiquidStack liquid) { throw internal(); }
    @Override public boolean contains(IIngredient ingredient) { throw internal(); }
    @Override public IItemStack applyNewTransform(IItemStack item) { throw internal(); }
    @Override public boolean hasNewTransformers() { throw internal(); }
    @Override public boolean hasTransformers() { throw internal(); }
    @Override public String toCommandString() { throw internal(); }
    @Override public String getName() { throw internal(); }
    @Override public String getDisplayName() { throw internal(); }
    @Override public void setDisplayName(String name) { throw internal(); }
    @Override public int getMaxStackSize() { throw internal(); }
    @Override public void setMaxStackSize(int amount) { throw internal(); }
    @Override public float getBlockHardness() { throw internal(); }
    @Override public void setBlockHardness(float hardness) { throw internal(); }
    @Override public int getDamage() { throw internal(); }
    @Override public int getMaxDamage() { throw internal(); }
    @Override public void setMaxDamage(int damage) { throw internal(); }
    @Override public int getMetadata() { throw internal(); }
    @Override public boolean getHasSubtypes() { throw internal(); }
    @Override public boolean isEmpty() { throw internal(); }
    @Override public boolean hasTag() { throw internal(); }
    @Override public ILiquidStack getLiquid() { throw internal(); }
    @Override public WeightedItemStack percent(float chance) { throw internal(); }
    @Override public WeightedItemStack weight(float chance) { throw internal(); }
    @Override public IIngredient anyDamage() { throw internal(); }
    @Override public IItemStack withDamage(int damage) { throw internal(); }
    @Override public IItemStack withAmount(int amount) { throw internal(); }
    @Override public IItemStack anyAmount() { throw internal(); }
    @Override public IItemStack withEmptyTag() { throw internal(); }
    @Override public IItemStack withDisplayName(String name) { throw internal(); }
    @Override public IItemStack withLore(String[] lore) { throw internal(); }
    @Override public IItemStack splitStack(int amount) { throw internal(); }
    @Override public List<IOreDictEntry> getOres() { throw internal(); }
    @Override public List<String> getToolClasses() { throw internal(); }
    @Override public int getItemEnchantability() { throw internal(); }
    @Override public IItemStack getContainerItem() { throw internal(); }
    @Override public boolean hasContainerItem() { throw internal(); }
    @Override public boolean isBeaconPayment() { throw internal(); }
    @Override public int getRepairCost() { throw internal(); }
    @Override public void setRepairCost(int cost) { throw internal(); }
    @Override public boolean isOnItemFrame() { throw internal(); }
    @Override public boolean isItemEnchanted() { throw internal(); }
    @Override public boolean isItemDamaged() { throw internal(); }
    @Override public boolean isDamageable() { throw internal(); }
    @Override public boolean isStackable() { throw internal(); }
    @Override public List<IEnchantment> getEnchantments() { throw internal(); }
    @Override public boolean isItemEnchantable() { throw internal(); }
    @Override public boolean hasEffect() { throw internal(); }
    @Override public boolean hasDisplayName() { throw internal(); }
    @Override public void clearCustomName() { throw internal(); }
    @Override public int getItemBurnTime() { throw internal(); }
    @Override public boolean showsDurabilityBar() { throw internal(); }
    @Override public boolean hasCustomEntity() { throw internal(); }
}
