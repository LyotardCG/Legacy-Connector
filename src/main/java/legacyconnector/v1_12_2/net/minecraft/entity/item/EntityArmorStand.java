package legacyconnector.v1_12_2.net.minecraft.entity.item;

import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataSerializers;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager;
import legacyconnector.v1_12_2.net.minecraft.util.math.Rotations;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 armour stand: a view of the modern one (poses, small, arms, base plate, marker). */
public class EntityArmorStand extends legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase {
    public static final DataParameter<Byte> STATUS = EntityDataManager.createKey(EntityArmorStand.class, DataSerializers.BYTE);
    private Rotations head = new Rotations(0.0F, 0.0F, 0.0F);
    private Rotations body = new Rotations(0.0F, 0.0F, 0.0F);
    private Rotations leftArm = new Rotations(-10.0F, 0.0F, -10.0F);
    private Rotations rightArm = new Rotations(-15.0F, 0.0F, 10.0F);
    private Rotations leftLeg = new Rotations(-1.0F, 0.0F, -1.0F);
    private Rotations rightLeg = new Rotations(1.0F, 0.0F, 1.0F);

    public EntityArmorStand(World world) {
        super(world);
        setSize(0.5F, 1.975F);
    }

    public EntityArmorStand(World world, double x, double y, double z) {
        this(world);
        setPosition(x, y, z);
    }

    protected EntityArmorStand(net.minecraft.world.entity.LivingEntity modern) {
        super(modern);
    }

    /** Phantom: the bits of the slots players cannot use, and the world time of the last punch. */
    @Deprecated
    public int disabledSlots;
    private int mcc$local_disabledSlots;
    @Deprecated
    public long punchCooldown;
    private long mcc$local_punchCooldown;

    public static int mcc$get$disabledSlots(EntityArmorStand e) {
        var m = e.mcc$entity instanceof net.minecraft.world.entity.decoration.ArmorStand s ? s : null;
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.ARMOR_STAND_DISABLED_SLOTS.getInt(m) : e.mcc$local_disabledSlots;
    }

    public static void mcc$set$disabledSlots(EntityArmorStand e, int v) {
        var m = e.mcc$entity instanceof net.minecraft.world.entity.decoration.ArmorStand s ? s : null;
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.ARMOR_STAND_DISABLED_SLOTS.set(m, v);
        else e.mcc$local_disabledSlots = v;
    }

    public static long mcc$get$punchCooldown(EntityArmorStand e) {
        var m = e.mcc$entity instanceof net.minecraft.world.entity.decoration.ArmorStand s ? s : null;
        return m != null ? org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.ARMOR_STAND_PUNCH_COOLDOWN.getLong(m) : e.mcc$local_punchCooldown;
    }

    public static void mcc$set$punchCooldown(EntityArmorStand e, long v) {
        var m = e.mcc$entity instanceof net.minecraft.world.entity.decoration.ArmorStand s ? s : null;
        if (m != null) org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122.ARMOR_STAND_PUNCH_COOLDOWN.set(m, v);
        else e.mcc$local_punchCooldown = v;
    }

    private net.minecraft.world.entity.decoration.ArmorStand mcc$stand() {
        return !mcc$hosted() && mcc$entity instanceof net.minecraft.world.entity.decoration.ArmorStand a ? a : null;
    }

    private static Rotations mcc$of(net.minecraft.core.Rotations r) {
        return new Rotations(r.getX(), r.getY(), r.getZ());
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(STATUS, (byte) 0);
    }

    private boolean mcc$flag(int mask) {
        Byte b = dataManager.get(STATUS);
        return b != null && (b & mask) != 0;
    }

    private void mcc$flag(int mask, boolean on) {
        var a = mcc$stand();
        if (a != null) {
            byte flags = a.getEntityData().get(net.minecraft.world.entity.decoration.ArmorStand.DATA_CLIENT_FLAGS);
            a.getEntityData().set(net.minecraft.world.entity.decoration.ArmorStand.DATA_CLIENT_FLAGS, (byte) (on ? flags | mask : flags & ~mask));
            return;
        }
        Byte b = dataManager.get(STATUS);
        byte flags = b == null ? 0 : b;
        dataManager.set(STATUS, (byte) (on ? flags | mask : flags & ~mask));
        if (mask != 1 && mask != 16) return;
        if (hasMarker()) setSize(0.0F, 0.0F);
        else if (isSmall()) setSize(0.25F, 0.9875F);
        else setSize(0.5F, 1.975F);
    }

    private void setSmall(boolean small) {
        mcc$flag(1, small);
    }

    private void setShowArms(boolean arms) {
        mcc$flag(4, arms);
    }

    private void setNoBasePlate(boolean without) {
        mcc$flag(8, without);
    }

    private void setMarker(boolean marker) {
        mcc$flag(16, marker);
    }

    private static final legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot[] MCC$ARMOR = {legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.FEET,
            legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.LEGS, legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.CHEST,
            legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.HEAD};
    private static final legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot[] MCC$HANDS = {legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.MAINHAND,
            legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot.OFFHAND};

    @Override
    public void writeEntityToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (mcc$stand() != null && mcc$ownTag(tag)) return;
        if (!mcc$itemsKept(tag)) {
            tag.setTag("ArmorItems", mcc$items(MCC$ARMOR));
            tag.setTag("HandItems", mcc$items(MCC$HANDS));
        }
        tag.setBoolean("Invisible", isInvisible());
        tag.setBoolean("Small", isSmall());
        tag.setBoolean("ShowArms", getShowArms());
        tag.setInteger("DisabledSlots", mcc$get$disabledSlots(this));
        tag.setBoolean("NoBasePlate", hasNoBasePlate());
        if (hasMarker()) tag.setBoolean("Marker", true);
        var pose = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound();
        for (int i = 0; i < MCC$PARTS.length; i++) {
            var turned = mcc$part(i);
            if (!MCC$DEFAULTS[i].equals(turned)) pose.setTag(MCC$PARTS[i], turned.writeToNBT());
        }
        tag.setTag("Pose", pose);
    }

    @Override
    public void readEntityFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (mcc$ownTag(tag) && (mcc$stand() != null || mcc$itemsKept(tag))) {
            mcc$olderSlots(tag, "ArmorItems", MCC$ARMOR);
            mcc$olderSlots(tag, "HandItems", MCC$HANDS);
        }
        if (mcc$stand() != null && mcc$ownTag(tag)) return;
        if (!mcc$itemsKept(tag)) {
            mcc$items(tag, "ArmorItems", MCC$ARMOR);
            mcc$items(tag, "HandItems", MCC$HANDS);
        }
        // a world saved before the layer wrote these keys has none of them: the stand stays as the mod's constructor made it
        if (mcc$ownTag(tag) && java.util.Arrays.stream(MCC$KEYS).noneMatch(tag::hasKey)) return;
        setInvisible(tag.getBoolean("Invisible"));
        setSmall(tag.getBoolean("Small"));
        setShowArms(tag.getBoolean("ShowArms"));
        mcc$set$disabledSlots(this, tag.getInteger("DisabledSlots"));
        setNoBasePlate(tag.getBoolean("NoBasePlate"));
        setMarker(tag.getBoolean("Marker"));
        mcc$set$noClip(this, hasNoGravity());
        var pose = tag.getCompoundTag("Pose");
        for (int i = 0; i < MCC$PARTS.length; i++) {
            var list = pose.getTagList(MCC$PARTS[i], 5);
            mcc$part(i, list.tagCount() == 0 ? MCC$DEFAULTS[i] : new Rotations(list));
        }
    }

    private static final String[] MCC$KEYS = {"Invisible", "Small", "ShowArms", "DisabledSlots", "NoBasePlate", "Marker", "Pose"};
    private static final String[] MCC$PARTS = {"Head", "Body", "LeftArm", "RightArm", "LeftLeg", "RightLeg"};
    private static final Rotations[] MCC$DEFAULTS = {new Rotations(0.0F, 0.0F, 0.0F), new Rotations(0.0F, 0.0F, 0.0F), new Rotations(-10.0F, 0.0F, -10.0F),
            new Rotations(-15.0F, 0.0F, 10.0F), new Rotations(-1.0F, 0.0F, -1.0F), new Rotations(1.0F, 0.0F, 1.0F)};

    private Rotations mcc$part(int i) {
        return switch (i) {
            case 0 -> getHeadRotation();
            case 1 -> getBodyRotation();
            case 2 -> getLeftArmRotation();
            case 3 -> getRightArmRotation();
            case 4 -> getLeftLegRotation();
            default -> getRightLegRotation();
        };
    }

    private void mcc$part(int i, Rotations r) {
        switch (i) {
            case 0 -> setHeadRotation(r);
            case 1 -> setBodyRotation(r);
            case 2 -> setLeftArmRotation(r);
            case 3 -> setRightArmRotation(r);
            case 4 -> setLeftLegRotation(r);
            default -> setRightLegRotation(r);
        }
    }

    /**
     * Whether the modern mob that hosts a mod's own stand has these two lists in {@code tag} already, in the present game's shape. It wrote them and has
     * read them; 1.12.2's shape in their place could not be read by it, nor its shape by 1.12.2's reader.
     */
    private boolean mcc$itemsKept(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        return mcc$ownTag(tag) && mcc$entity instanceof net.minecraft.world.entity.Mob;
    }

    private legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList mcc$items(legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot[] slots) {
        var list = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList();
        for (var slot : slots) {
            var item = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound();
            var stack = getItemStackFromSlot(slot);
            if (!stack.isEmpty()) stack.writeToNBT(item);
            list.appendTag(item);
        }
        return list;
    }

    private void mcc$items(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag, String key, legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot[] slots) {
        if (!tag.hasKey(key, 9)) return;
        var list = tag.getTagList(key, 10);
        for (int i = 0; i < slots.length; i++) mcc$putLoaded(slots[i], list.getCompoundTagAt(i));
    }

    /** A small stand counts as a child: half the eye height. */
    @Override
    public boolean isChild() {
        return isSmall();
    }

    public boolean isSmall() {
        var a = mcc$stand();
        return a != null ? a.isSmall() : mcc$flag(1);
    }

    public boolean getShowArms() {
        var a = mcc$stand();
        return a != null ? a.isShowArms() : mcc$flag(4);
    }

    public boolean hasNoBasePlate() {
        var a = mcc$stand();
        return a != null ? a.isNoBasePlate() : mcc$flag(8);
    }

    public boolean hasMarker() {
        var a = mcc$stand();
        return a != null ? a.isMarker() : mcc$flag(16);
    }

    public Rotations getHeadRotation() {
        var a = mcc$stand();
        if (a != null) return mcc$of(a.getHeadPose());
        return head;
    }

    public void setHeadRotation(Rotations r) {
        var a = mcc$stand();
        if (a != null && r != null) a.setHeadPose(r.mcc$modern());
        else if (r != null) head = r;
    }

    public Rotations getBodyRotation() {
        var a = mcc$stand();
        if (a != null) return mcc$of(a.getBodyPose());
        return body;
    }

    public void setBodyRotation(Rotations r) {
        var a = mcc$stand();
        if (a != null && r != null) a.setBodyPose(r.mcc$modern());
        else if (r != null) body = r;
    }

    public Rotations getLeftArmRotation() {
        var a = mcc$stand();
        if (a != null) return mcc$of(a.getLeftArmPose());
        return leftArm;
    }

    public void setLeftArmRotation(Rotations r) {
        var a = mcc$stand();
        if (a != null && r != null) a.setLeftArmPose(r.mcc$modern());
        else if (r != null) leftArm = r;
    }

    public Rotations getRightArmRotation() {
        var a = mcc$stand();
        if (a != null) return mcc$of(a.getRightArmPose());
        return rightArm;
    }

    public void setRightArmRotation(Rotations r) {
        var a = mcc$stand();
        if (a != null && r != null) a.setRightArmPose(r.mcc$modern());
        else if (r != null) rightArm = r;
    }

    public Rotations getLeftLegRotation() {
        var a = mcc$stand();
        if (a != null) return mcc$of(a.getLeftLegPose());
        return leftLeg;
    }

    public void setLeftLegRotation(Rotations r) {
        var a = mcc$stand();
        if (a != null && r != null) a.setLeftLegPose(r.mcc$modern());
        else if (r != null) leftLeg = r;
    }

    public Rotations getRightLegRotation() {
        var a = mcc$stand();
        if (a != null) return mcc$of(a.getRightLegPose());
        return rightLeg;
    }

    public void setRightLegRotation(Rotations r) {
        var a = mcc$stand();
        if (a != null && r != null) a.setRightLegPose(r.mcc$modern());
        else if (r != null) rightLeg = r;
    }

    @Override
    protected legacyconnector.v1_12_2.net.minecraft.util.SoundEvent getHurtSound(legacyconnector.v1_12_2.net.minecraft.util.DamageSource source) {
        return legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_ARMORSTAND_HIT;
    }

    @Override
    protected legacyconnector.v1_12_2.net.minecraft.util.SoundEvent getDeathSound() {
        return legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_ARMORSTAND_BREAK;
    }

    @Override
    protected legacyconnector.v1_12_2.net.minecraft.util.SoundEvent getFallSound(int height) {
        return legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_ARMORSTAND_FALL;
    }

    @Override
    public float getEyeHeight() {
        return mcc$hosted() ? mcc$get$height(this) * (isChild() ? 0.5F : 0.9F) : super.getEyeHeight();
    }
}
