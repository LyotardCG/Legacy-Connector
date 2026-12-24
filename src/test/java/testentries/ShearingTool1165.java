package testentries;

import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.ToolType1165;

/** A Forge 36 mod's multi-tool (outside the layer's packages) whose shearing mode is its own tool type "shears", as translated code keeps it. */
public class ShearingTool1165 extends Item {
    public boolean shearing = true;

    public ShearingTool1165() {
        super(new Item.Properties());
    }

    public Set<ToolType1165> getToolTypes(ItemStack stack) {
        return shearing ? Set.of(ToolType1165.get("shears"), ToolType1165.PICKAXE) : Set.of(ToolType1165.PICKAXE);
    }
}
