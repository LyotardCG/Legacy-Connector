package legacyconnector.v1_12_2.crafttweaker.mc1120.enchantments;

import legacyconnector.v1_12_2.crafttweaker.api.enchantments.IEnchantment;
import legacyconnector.v1_12_2.crafttweaker.api.enchantments.IEnchantmentDefinition;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemStack;
import legacyconnector.v1_12_2.crafttweaker.mc1120.item.MCItemStack;
import legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList;

public class MCEnchantment implements IEnchantment {
    private final Enchantment definition;
    private int level;

    public MCEnchantment(int id, int level) {
        this(Enchantment.getEnchantmentByID(id), level);
    }

    public MCEnchantment(Enchantment definition, int level) {
        this.definition = definition;
        this.level = level;
    }

    @Override public IEnchantmentDefinition getDefinition() { return new MCEnchantmentDefinition(definition); }
    @Override public int getLevel() { return level; }
    @Override public void setLevel(int level) { this.level = level; }
    @Override public String displayName() { return definition.getTranslatedName(level); }

    @Override
    public NBTTagCompound makeNBTInternal() {
        NBTTagCompound entry = new NBTTagCompound();
        entry.setShort("id", (short) getDefinition().getID());
        entry.setShort("lvl", (short) level);
        return entry;
    }

    @Override
    public IItemStack makeBook() {
        NBTTagList stored = new NBTTagList();
        stored.appendTag(makeNBTInternal());
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("StoredEnchantments", stored);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.setTagCompound(tag);
        return new MCItemStack(book);
    }
}
