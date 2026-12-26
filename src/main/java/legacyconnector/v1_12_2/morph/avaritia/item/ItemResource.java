package legacyconnector.v1_12_2.morph.avaritia.item;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;

/** The eight materials as the subtypes of one item. A stack of a subtype is the native mod's item, see {@code ModItems.resource}. */
public class ItemResource extends Item {
    /** The native items' names; the place in the list is the metadata, as add-ons for the original write it in their recipes. */
    public static final List<String> mcc$NATIVE = List.of("diamond_lattice", "crystal_matrix_ingot", "neutron_pile", "neutron_nugget", "neutron_ingot",
            "infinity_catalyst", "infinity_ingot", "record_fragment");

    public ItemResource() {
        setHasSubtypes(true);
        setUnlocalizedName("avaritia:resource");
        setRegistryName("avaritia:resource");
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> list) {
        for (int meta = 0; meta < mcc$NATIVE.size(); meta++) list.add(new ItemStack(this, 1, meta));
    }
}
