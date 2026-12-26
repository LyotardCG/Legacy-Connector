package testentries;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.kylebeep.legacyconnector.v1_16_5.migrate.ToolType1165;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyCreativeModeTab1192;

/** A mod's item (outside the layer's packages) with one method whose signature names a client class, beside the overrides the layer asks for. */
public class ClientMethodItem1201 extends Item {
    public ClientMethodItem1201() {
        super(new Item.Properties());
    }

    public ServerRefusedType1201 renderer() {
        return null;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return true;
    }

    /** An entity's method, asked by class only: the name the loader gives an override of {@code getEyeHeight(pose)}. */
    public float mcc$legacyPoseEyeHeight(Pose pose) {
        return 0;
    }

    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    public Set<ToolType1165> getToolTypes(ItemStack stack) {
        return Set.of(ToolType1165.PICKAXE);
    }

    public void fillItemCategory(LegacyCreativeModeTab1192 tab, NonNullList<ItemStack> items) {
        items.add(new ItemStack(Items.STICK));
        items.add(new ItemStack(Items.STONE));
    }

    protected boolean allowdedIn(LegacyCreativeModeTab1192 tab) {
        return true;
    }

    public Collection<LegacyCreativeModeTab1192> getCreativeTabs() {
        return List.of(LegacyCreativeModeTab1192.TAB_MISC);
    }
}
