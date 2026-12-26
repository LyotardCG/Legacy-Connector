package legacyconnector.v1_12_2.net.minecraft.entity.item;

import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 furnace minecart (pushes itself while it has fuel). */
public class EntityMinecartFurnace extends EntityMinecart {
    public EntityMinecartFurnace(World world) {
        super(world);
    }

    public EntityMinecartFurnace(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    protected EntityMinecartFurnace(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    private static final legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter<Boolean> POWERED = legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager
            .createKey(EntityMinecartFurnace.class, legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers.BOOLEAN);

    @Override
    protected void entityInit() {
        super.entityInit();
        getDataManager().register(POWERED, false);
    }

    /** Whether the furnace burns (it shows lit then). */
    protected boolean isMinecartPowered() {
        return getDataManager().get(POWERED);
    }

    protected void setMinecartPowered(boolean powered) {
        getDataManager().set(POWERED, powered);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState getDefaultDisplayTile() {
        return (isMinecartPowered() ? legacyconnector.v1_12_2.net.minecraft.init.Blocks.LIT_FURNACE : legacyconnector.v1_12_2.net.minecraft.init.Blocks.FURNACE).getDefaultState()
                .withProperty(legacyconnector.v1_12_2.net.minecraft.block.BlockFurnace.FACING, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.NORTH);
    }

    @Override
    public Type getType() {
        return Type.FURNACE;
    }

    /** Phantom: where the furnace pushes the cart. */
    @Deprecated
    public double pushX;
    @Deprecated
    public double pushZ;
    private double mcc$local_pushX;
    private double mcc$local_pushZ;
    private int fuel;

    public static double mcc$get$pushX(EntityMinecartFurnace e) {
        return e.mcc$cart() instanceof net.minecraft.world.entity.vehicle.MinecartFurnace f ? f.xPush : e.mcc$local_pushX;
    }

    public static void mcc$set$pushX(EntityMinecartFurnace e, double v) {
        if (e.mcc$cart() instanceof net.minecraft.world.entity.vehicle.MinecartFurnace f) f.xPush = v;
        else e.mcc$local_pushX = v;
    }

    public static double mcc$get$pushZ(EntityMinecartFurnace e) {
        return e.mcc$cart() instanceof net.minecraft.world.entity.vehicle.MinecartFurnace f ? f.zPush : e.mcc$local_pushZ;
    }

    public static void mcc$set$pushZ(EntityMinecartFurnace e, double v) {
        if (e.mcc$cart() instanceof net.minecraft.world.entity.vehicle.MinecartFurnace f) f.zPush = v;
        else e.mcc$local_pushZ = v;
    }

    @Override
    protected void writeEntityToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (mcc$cart() != null && mcc$ownTag(tag)) return;
        tag.setDouble("PushX", mcc$get$pushX(this));
        tag.setDouble("PushZ", mcc$get$pushZ(this));
        if (mcc$cart() != null) mcc$writeKept(tag, "Fuel");
        else tag.setShort("Fuel", (short) fuel);
    }

    @Override
    protected void readEntityFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (mcc$cart() != null && mcc$ownTag(tag)) return;
        mcc$set$pushX(this, tag.getDouble("PushX"));
        mcc$set$pushZ(this, tag.getDouble("PushZ"));
        fuel = tag.getShort("Fuel");
        if (mcc$cart() != null) mcc$readKept(tag, "Fuel");
    }
}
