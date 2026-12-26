package legacyconnector.v1_12_2.net.minecraft.entity.item;

import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 firework rocket: {@code new EntityFireworkRocket(world, x, y, z, stack)} is a modern rocket of that firework. */
public class EntityFireworkRocket extends legacyconnector.v1_12_2.net.minecraft.entity.Entity {
    public EntityFireworkRocket(World world) {
        super(world);
        setSize(0.25F, 0.25F);
    }

    public EntityFireworkRocket(World world, double x, double y, double z, legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
        this(world);
        setPosition(x, y, z);
        var m = mcc$self();
        if (m == null && stack != null && !stack.isEmpty()) {
            mcc$item = stack.copy();
            mcc$lifetime = 10 * (1 + (stack.hasTagCompound() ? stack.getTagCompound().getCompoundTag("Fireworks").getByte("Flight") : 0)) + rand.nextInt(6) + rand.nextInt(7);
        }
        if (m != null && !m.isAddedToWorld()) {
            var modern = org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(stack);
            // the Fireworks tag says how it flies and explodes, whatever item holds it (a mod's own rocket)
            if (stack != null && stack.getTagCompound() != null && stack.getTagCompound().hasKey("Fireworks", 10)) {
                modern = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FIREWORK_ROCKET);
                modern.getOrCreateTag().put("Fireworks", stack.getTagCompound().mcc$modern().getCompound("Fireworks").copy());
            }
            var tag = new net.minecraft.nbt.CompoundTag();
            m.saveWithoutId(tag);
            if (!modern.isEmpty()) tag.put("FireworksItem", modern.save(new net.minecraft.nbt.CompoundTag()));
            var fireworks = modern.getTagElement("Fireworks");
            int flight = 1 + (fireworks == null ? 0 : fireworks.getByte("Flight"));
            tag.putInt("LifeTime", 10 * flight + rand.nextInt(6) + rand.nextInt(7));
            m.load(tag);
            m.setDeltaMovement(rand.nextGaussian() * 0.001D, 0.05D, rand.nextGaussian() * 0.001D);
        }
    }

    protected EntityFireworkRocket(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    /** Phantom: the gliding entity the rocket boosts (the modern rocket's attached entity). */
    @Deprecated
    public legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase boostedEntity;
    private static final java.lang.reflect.Field MCC$ATTACHED = mcc$attachedField();

    private static java.lang.reflect.Field mcc$attachedField() {
        try {
            return net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(net.minecraft.world.entity.projectile.FireworkRocketEntity.class, "f_37024_");
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase mcc$get$boostedEntity(EntityFireworkRocket e) {
        var m = e.mcc$self();
        if (m == null || MCC$ATTACHED == null) return null;
        try {
            return MCC$ATTACHED.get(m) instanceof net.minecraft.world.entity.LivingEntity l
                    && org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.wrap(l) instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase v ? v : null;
        } catch (IllegalAccessException ex) {
            return null;
        }
    }

    public static void mcc$set$boostedEntity(EntityFireworkRocket e, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase v) {
        var m = e.mcc$self();
        if (m == null || MCC$ATTACHED == null) return;
        try {
            MCC$ATTACHED.set(m, v == null ? null : v.mcc$living());
        } catch (IllegalAccessException ex) {
            // keeps the attached entity
        }
    }

    /** Phantom: the ticks the rocket flies before it explodes ({@link #mcc$get$lifetime}; the modern rocket's {@code lifetime}). */
    @Deprecated
    public int lifetime;
    private static final java.lang.reflect.Field MCC$LIFETIME = mcc$lifetimeField();

    private static java.lang.reflect.Field mcc$lifetimeField() {
        try {
            return net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(net.minecraft.world.entity.projectile.FireworkRocketEntity.class, "f_37023_");
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static int mcc$get$lifetime(EntityFireworkRocket e) {
        var m = e.mcc$self();
        if (m == null || MCC$LIFETIME == null) return e.mcc$lifetime;
        try {
            return MCC$LIFETIME.getInt(m);
        } catch (IllegalAccessException ex) {
            return 0;
        }
    }

    public static void mcc$set$lifetime(EntityFireworkRocket e, int v) {
        var m = e.mcc$self();
        if (m == null || MCC$LIFETIME == null) {
            e.mcc$lifetime = v;
            return;
        }
        try {
            MCC$LIFETIME.setInt(m, v);
        } catch (IllegalAccessException ex) {
            // keeps the flight time
        }
    }

    protected net.minecraft.world.entity.projectile.FireworkRocketEntity mcc$self() {
        return !mcc$hosted() && mcc$entity instanceof net.minecraft.world.entity.projectile.FireworkRocketEntity m ? m : null;
    }

    @Override
    protected void entityInit() {
    }

    /** Whether it boosts an elytra flyer (the modern rocket's own check). */
    public boolean isAttachedToEntity() {
        var m = mcc$self();
        if (m == null) return false;
        try {
            var method = net.minecraft.world.entity.projectile.FireworkRocketEntity.class.getDeclaredMethod("isAttachedToEntity");
            method.setAccessible(true);
            return (Boolean) method.invoke(m);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }


    /** A rocket that boosts a gliding entity (elytra): flies with it and is attached to it. */
    public EntityFireworkRocket(World world, legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase boosted) {
        this(world, boosted == null ? 0.0D : boosted.mcc$x(), boosted == null ? 0.0D : boosted.mcc$y(), boosted == null ? 0.0D : boosted.mcc$z(), stack);
        mcc$set$boostedEntity(this, boosted);
    }

    private int fireworkAge;
    private int mcc$lifetime;
    private legacyconnector.v1_12_2.net.minecraft.item.ItemStack mcc$item = legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY;

    @Override
    public void writeEntityToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        if (mcc$self() != null && mcc$ownTag(tag)) return;
        if (mcc$self() != null) mcc$writeKept(tag, "Life", "LifeTime");
        else tag.setInteger("Life", fireworkAge);
        tag.setInteger("LifeTime", mcc$get$lifetime(this));
        var item = mcc$self() != null ? org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.fromModern(mcc$self().getItem()) : mcc$item;
        if (!item.isEmpty()) tag.setTag("FireworksItem", item.writeToNBT(new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound()));
    }

    @Override
    public void readEntityFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        if (mcc$self() != null && mcc$ownTag(tag)) return;
        fireworkAge = tag.getInteger("Life");
        var item = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(tag.getCompoundTag("FireworksItem"));
        if (!item.isEmpty()) mcc$item = item;
        if (mcc$self() == null) {
            mcc$lifetime = tag.getInteger("LifeTime");
            return;
        }
        mcc$reload(saved -> {
            saved.putInt("Life", tag.getInteger("Life"));
            saved.putInt("LifeTime", tag.getInteger("LifeTime"));
            if (!item.isEmpty()) saved.put("FireworksItem", org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(item).save(new net.minecraft.nbt.CompoundTag()));
        });
    }
}
