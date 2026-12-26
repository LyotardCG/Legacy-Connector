package legacyconnector.v1_12_2.net.minecraft.entity.monster;

import static org.kylebeep.legacyconnector.v1_12_2.entity.Sounds1122.legacy;

import legacyconnector.v1_12_2.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.sounds.SoundEvents;

/** 1.12.2 shulker: sits on a block face and shoots homing bullets (a view reads the modern shulker). */
public class EntityShulker extends EntityGolem implements IMob {
    public EntityShulker(World world) {
        super(world);
        experienceValue = 5;
        setSize(1.0F, 1.0F);
        if (!mcc$existingNativeView()) mcc$set$isImmuneToFire(this, true);
    }

    protected EntityShulker(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    protected net.minecraft.world.entity.monster.Shulker mcc$self() {
        return mcc$entity instanceof net.minecraft.world.entity.monster.Shulker m ? m : null;
    }

    /** Phantom: how far the shell is open now and a tick ago, and the ticks left of the slide to a new block. */
    @Deprecated
    public float prevPeekAmount;
    private float mcc$local_prevPeekAmount;
    @Deprecated
    public float peekAmount;
    private float mcc$local_peekAmount;
    @Deprecated
    public int clientSideTeleportInterpolation;
    private int mcc$local_clientSideTeleportInterpolation;

    public static float mcc$get$prevPeekAmount(EntityShulker e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.SHULKER_PREV_PEEK_AMOUNT.getFloat(m) : e.mcc$local_prevPeekAmount;
    }

    public static void mcc$set$prevPeekAmount(EntityShulker e, float v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.SHULKER_PREV_PEEK_AMOUNT.set(m, v);
        else e.mcc$local_prevPeekAmount = v;
    }

    public static float mcc$get$peekAmount(EntityShulker e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.SHULKER_PEEK_AMOUNT.getFloat(m) : e.mcc$local_peekAmount;
    }

    public static void mcc$set$peekAmount(EntityShulker e, float v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.SHULKER_PEEK_AMOUNT.set(m, v);
        else e.mcc$local_peekAmount = v;
    }

    public static int mcc$get$clientSideTeleportInterpolation(EntityShulker e) {
        var m = e.mcc$self();
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.SHULKER_CLIENT_SIDE_TELEPORT_INTERPOLATION.getInt(m) : e.mcc$local_clientSideTeleportInterpolation;
    }

    public static void mcc$set$clientSideTeleportInterpolation(EntityShulker e, int v) {
        var m = e.mcc$self();
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.SHULKER_CLIENT_SIDE_TELEPORT_INTERPOLATION.set(m, v);
        else e.mcc$local_clientSideTeleportInterpolation = v;
    }

    public legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos getAttachmentPos() {
        var m = mcc$self();
        return m != null && !mcc$hosted() ? legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.mcc$of(m.blockPosition()) : dataManager.get(ATTACHED_BLOCK_POS).orNull();
    }

    public void setAttachmentPos(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
        if (!mcc$view()) dataManager.set(ATTACHED_BLOCK_POS, com.google.common.base.Optional.fromNullable(pos));
        else if (pos != null) setPosition(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
    }

    public legacyconnector.v1_12_2.net.minecraft.util.EnumFacing getAttachmentFacing() {
        var m = mcc$self();
        return m != null && !mcc$hosted() ? legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.mcc$of(m.getAttachFace()) : dataManager.get(ATTACHED_FACE);
    }

    public legacyconnector.v1_12_2.net.minecraft.item.EnumDyeColor getColor() {
        if (!mcc$view()) return legacyconnector.v1_12_2.net.minecraft.item.EnumDyeColor.byMetadata(dataManager.get(COLOR));
        var m = mcc$self();
        var c = m == null ? null : m.getColor();
        return c == null ? legacyconnector.v1_12_2.net.minecraft.item.EnumDyeColor.PURPLE : legacyconnector.v1_12_2.net.minecraft.item.EnumDyeColor.byMetadata(c.getId());
    }

    /** How far the shell is open (0 closed, 1 fully open) at the partial tick: the modern shulker's own animation. */
    public float getClientPeekAmount(float partialTicks) {
        var m = mcc$self();
        return m != null ? m.getClientPeekAmount(partialTicks) : 0.0F;
    }

    /**
     * Sets how open the shell is (0 closed, up to 100 fully open): a closed shell takes the armour bonus and plays the close sound, an
     * opened one the open sound (the modern shulker's own setter does all of it).
     */
    public void updateArmorModifier(int peek) {
        var m = mcc$self();
        if (m == null) return;
        try {
            var method = net.minecraftforge.fml.util.ObfuscationReflectionHelper.findMethod(net.minecraft.world.entity.monster.Shulker.class, "m_33418_", int.class);
            method.invoke(m, peek);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // keeps the shell as it is
        }
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(30.0D);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return legacy(SoundEvents.SHULKER_AMBIENT);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return legacy(SoundEvents.SHULKER_HURT);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return legacy(SoundEvents.SHULKER_DEATH);
    }

    @Override
    protected ResourceLocation getLootTable() {
        return new ResourceLocation("minecraft", "entities/shulker");
    }

    protected static final DataParameter<legacyconnector.v1_12_2.net.minecraft.util.EnumFacing> ATTACHED_FACE = EntityDataManager.createKey(EntityShulker.class, DataSerializers.FACING);
    protected static final DataParameter<com.google.common.base.Optional<legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos>> ATTACHED_BLOCK_POS = EntityDataManager.createKey(EntityShulker.class, DataSerializers.OPTIONAL_BLOCK_POS);
    protected static final DataParameter<Byte> PEEK_TICK = EntityDataManager.createKey(EntityShulker.class, DataSerializers.BYTE);
    protected static final DataParameter<Byte> COLOR = EntityDataManager.createKey(EntityShulker.class, DataSerializers.BYTE);

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(ATTACHED_FACE, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.DOWN);
        dataManager.register(ATTACHED_BLOCK_POS, com.google.common.base.Optional.absent());
        dataManager.register(PEEK_TICK, (byte) 0);
        dataManager.register(COLOR, (byte) legacyconnector.v1_12_2.net.minecraft.item.EnumDyeColor.PURPLE.getMetadata());
    }

    /** How far the shell is to open (0 to 100). */
    public int getPeekTick() {
        return mcc$view() ? mcc$saved().getByte("Peek") : dataManager.get(PEEK_TICK);
    }

    private boolean mcc$view() {
        return mcc$self() != null && !mcc$hosted();
    }

    @Override
    public void writeEntityToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (mcc$view() && mcc$ownTag(tag)) return;
        if (mcc$view()) {
            mcc$writeKept(tag, "AttachFace", "Peek", "Color");
        } else {
            tag.setByte("AttachFace", (byte) dataManager.get(ATTACHED_FACE).getIndex());
            tag.setByte("Peek", dataManager.get(PEEK_TICK));
            tag.setByte("Color", dataManager.get(COLOR));
        }
        var at = getAttachmentPos();
        if (at == null) return;
        tag.setInteger("APX", at.getX());
        tag.setInteger("APY", at.getY());
        tag.setInteger("APZ", at.getZ());
    }

    @Override
    public void readEntityFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (mcc$view() && mcc$ownTag(tag)) return;
        if (mcc$view()) {
            mcc$readKept(tag, "AttachFace", "Peek", "Color");
        } else {
            dataManager.set(ATTACHED_FACE, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.byIndex(tag.getByte("AttachFace")));
            dataManager.set(PEEK_TICK, tag.getByte("Peek"));
            // a save of the layer's from before had no colour: it stays purple
            if (tag.hasKey("Color", 99) || !mcc$ownTag(tag)) dataManager.set(COLOR, tag.getByte("Color"));
        }
        if (tag.hasKey("APX")) setAttachmentPos(new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(tag.getInteger("APX"), tag.getInteger("APY"), tag.getInteger("APZ")));
        else if (!mcc$view()) dataManager.set(ATTACHED_BLOCK_POS, com.google.common.base.Optional.absent());
    }

    @Override
    public float getEyeHeight() {
        return mcc$hosted() ? 0.5F : super.getEyeHeight();
    }
}
