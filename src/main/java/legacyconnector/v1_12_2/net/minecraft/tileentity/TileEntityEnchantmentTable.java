package legacyconnector.v1_12_2.net.minecraft.tileentity;

/**
 * 1.12.2's enchanting table tile entity: its custom name and the book animation fields (mods' tables extend it and their renderers read
 * the fields). A table of the game is seen through a view; the game animates its own book.
 */
public class TileEntityEnchantmentTable extends TileEntity implements legacyconnector.v1_12_2.net.minecraft.util.ITickable,
        legacyconnector.v1_12_2.net.minecraft.world.IInteractionObject {
    public int tickCount;
    public float pageFlip;
    public float pageFlipPrev;
    public float flipT;
    public float flipA;
    public float bookSpread;
    public float bookSpreadPrev;
    public float bookRotation;
    public float bookRotationPrev;
    public float tRot;
    private String customName;

    @Override
    public void update() {
        bookSpreadPrev = bookSpread;
        bookRotationPrev = bookRotation;
        pageFlipPrev = pageFlip;
        ++tickCount;
    }

    @Override
    public String getName() {
        return hasCustomName() ? customName : "container.enchant";
    }

    @Override
    public boolean hasCustomName() {
        return customName != null && !customName.isEmpty();
    }

    public void setCustomName(String customNameIn) {
        customName = customNameIn;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound writeToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound compound) {
        super.writeToNBT(compound);
        if (hasCustomName()) compound.setString("CustomName", customName);
        return compound;
    }

    @Override
    public void readFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound compound) {
        super.readFromNBT(compound);
        if (compound.hasKey("CustomName", 8)) customName = compound.getString("CustomName");
    }

    @Override
    public String getGuiID() {
        return "minecraft:enchanting_table";
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.inventory.Container createContainer(legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer playerInventory,
            legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer playerIn) {
        return new legacyconnector.v1_12_2.net.minecraft.inventory.ContainerEnchantment(playerInventory, world, pos);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent getDisplayName() {
        return hasCustomName() ? new legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString(getName()) : new legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation(getName());
    }
}
