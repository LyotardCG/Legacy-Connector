package legacyconnector.v1_12_2.net.minecraft.entity;

import legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionType;
import legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 lingering potion cloud: {@code new EntityAreaEffectCloud(world, x, y, z)} is a modern cloud, and its setters (radius, duration,
 * wait time, growth, particle, potion, effects, colour, owner) configure the modern one.
 */
public class EntityAreaEffectCloud extends Entity {
    private float mcc$radius = 0.5F;
    private int mcc$duration = 600;
    private int mcc$color;
    private boolean mcc$colorExplicit;
    private PotionType mcc$potionType;

    /** Phantom: 1.12.2's potion of the cloud, read and written through {@link #setPotion}. */
    @Deprecated
    private PotionType potion;

    public static PotionType mcc$get$potion(EntityAreaEffectCloud cloud) {
        return cloud.mcc$potionType;
    }

    public static void mcc$set$potion(EntityAreaEffectCloud cloud, PotionType value) {
        cloud.setPotion(value);
    }
    private final java.util.List<PotionEffect> mcc$added = new java.util.ArrayList<>();

    public EntityAreaEffectCloud(World world) {
        super(world);
        // a view of a cloud already in the world keeps its physics flag
        if (!mcc$existingNativeView()) mcc$set$noClip(this, true);
        mcc$set$isImmuneToFire(this, true);
        // a view of a cloud already in the world keeps its radius
        if (!mcc$existingNativeView()) setRadius(3.0F);
    }

    public EntityAreaEffectCloud(World world, double x, double y, double z) {
        this(world);
        setPosition(x, y, z);
    }

    protected EntityAreaEffectCloud(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    private net.minecraft.world.entity.AreaEffectCloud mcc$cloud() {
        return mcc$entity instanceof net.minecraft.world.entity.AreaEffectCloud c ? c : null;
    }

    @Override
    protected void entityInit() {
    }

    public void setRadius(float radius) {
        mcc$radius = radius;
        var c = mcc$cloud();
        if (c != null) c.setRadius(radius);
    }

    public float getRadius() {
        var c = mcc$cloud();
        return c != null ? c.getRadius() : mcc$radius;
    }

    public void setDuration(int duration) {
        mcc$duration = duration;
        var c = mcc$cloud();
        if (c != null) c.setDuration(duration);
    }

    public int getDuration() {
        var c = mcc$cloud();
        return c != null ? c.getDuration() : mcc$duration;
    }

    public void setWaitTime(int ticks) {
        var c = mcc$cloud();
        waitTime = ticks;
        if (c != null) c.setWaitTime(ticks);
    }

    public void setRadiusOnUse(float radius) {
        var c = mcc$cloud();
        radiusOnUse = radius;
        if (c != null) c.setRadiusOnUse(radius);
    }

    public void setRadiusPerTick(float radius) {
        var c = mcc$cloud();
        radiusPerTick = radius;
        if (c != null) c.setRadiusPerTick(radius);
    }

    public void setDurationOnUse(int duration) {
        var c = mcc$cloud();
        durationOnUse = duration;
        if (c != null) c.setDurationOnUse(duration);
    }

    public void setParticle(EnumParticleTypes particle) {
        if (particle != null) mcc$particle = particle;
        var c = mcc$cloud();
        if (c == null || particle == null) return;
        var options = particle.mcc$modern(0.0D, 0.0D, 0.0D);
        if (options != null) c.setParticle(options);
    }

    public EnumParticleTypes getParticle() {
        return mcc$particle;
    }

    public void setPotion(PotionType potion) {
        var c = mcc$cloud();
        var modern = potion == null ? null : potion.mcc$modern();
        if (c != null && modern != null) c.setPotion(modern.value());
        mcc$potionType = potion;
        mcc$refreshColor();
    }

    /**
     * 1.12 mixed the cloud's colour from its potion's and its own effects (those that show particles) whenever they changed, unless a
     * colour was set. The modern cloud mixes it itself, but from the converted effects, and drops to the default water blue when
     * none converted (Scape and Run Parasites' Call of the Hive clouds, whose effect hides its particles: blue swirls instead of the
     * 1.12 colour, #110).
     */
    private void mcc$refreshColor() {
        if (mcc$colorExplicit) return;
        java.util.List<PotionEffect> all = new java.util.ArrayList<>();
        if (mcc$potionType != null) all.addAll(mcc$potionType.getEffects());
        all.addAll(mcc$added);
        if (all.isEmpty()) return;
        mcc$applyColor(legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.getPotionColorFromEffectList(all));
    }

    /** Phantom field: {@link #mcc$get$effects}. */
    @Deprecated
    private java.util.List<PotionEffect> effects;
    private final java.util.List<PotionEffect> mcc$localEffects = new java.util.ArrayList<>();

    /** effects: the cloud's own effects besides its potion's (the modern cloud's custom effects). */
    public static java.util.List<PotionEffect> mcc$get$effects(EntityAreaEffectCloud e) {
        var c = e.mcc$cloud();
        if (c == null) return e.mcc$localEffects;
        java.util.List<PotionEffect> out = new java.util.ArrayList<>();
        var tag = new net.minecraft.nbt.CompoundTag();
        c.saveWithoutId(tag);
        // 1.20.1 saves the cloud's own effects as an "Effects" list
        var list = tag.getList("Effects", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var m = net.minecraft.world.effect.MobEffectInstance.load(list.getCompound(i));
            if (m != null) out.add(PotionEffect.mcc$fromModern(m));
        }
        return out;
    }

    public static void mcc$set$effects(EntityAreaEffectCloud e, java.util.List<PotionEffect> v) {
        e.mcc$localEffects.clear();
        if (v != null) e.mcc$localEffects.addAll(v);
        var c = e.mcc$cloud();
        if (c == null) return;
        // 1.20.1 has no setter for the effect list: rewrite the "Effects" list of its saved data and load it back
        var tag = new net.minecraft.nbt.CompoundTag();
        c.saveWithoutId(tag);
        var list = new net.minecraft.nbt.ListTag();
        if (v != null) for (PotionEffect p : v) if (p != null && p.mcc$toModern() != null) list.add(p.mcc$toModern().save(new net.minecraft.nbt.CompoundTag()));
        tag.put("Effects", list);
        c.load(tag);
        e.mcc$added.clear();
        if (v != null) e.mcc$added.addAll(v);
        e.mcc$refreshColor();
    }

    public void addEffect(PotionEffect effect) {
        var c = mcc$cloud();
        var modern = effect == null ? null : effect.mcc$toModern();
        if (c != null && modern != null) c.addEffect(modern);
        else if (c == null && effect != null) mcc$localEffects.add(effect);
        if (effect != null) mcc$added.add(effect);
        mcc$refreshColor();
    }

    /** A custom cloud colour (the modern cloud keeps the colour with its potion contents). */
    public void setColor(int color) {
        mcc$colorExplicit = true;
        mcc$applyColor(color);
    }

    private void mcc$applyColor(int color) {
        mcc$color = color;
        var c = mcc$cloud();
        if (c == null) return;
        var tag = new net.minecraft.nbt.CompoundTag();
        c.saveWithoutId(tag);
        var contents = tag.getCompound("potion_contents");
        contents.putInt("custom_color", color);
        tag.put("potion_contents", contents);
        c.load(tag);
    }

    public int getColor() {
        return mcc$color;
    }

    public void setOwner(EntityLivingBase owner) {
        ownerUniqueId = owner == null ? null : owner.getUniqueID();
        var c = mcc$cloud();
        if (c != null) c.setOwner(owner != null && owner.mcc$entity instanceof net.minecraft.world.entity.LivingEntity l ? l : null);
    }

    public EntityLivingBase getOwner() {
        var c = mcc$cloud();
        return c == null ? null : org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.wrap(c.getOwner()) instanceof EntityLivingBase l ? l : null;
    }

    private int waitTime = 20;
    private int reapplicationDelay = 20;
    private int durationOnUse;
    private float radiusOnUse;
    private float radiusPerTick;
    private java.util.UUID ownerUniqueId;
    private EnumParticleTypes mcc$particle = EnumParticleTypes.SPELL_MOB;
    private int mcc$param1;
    private int mcc$param2;

    public int getParticleParam1() {
        return mcc$param1;
    }

    public void setParticleParam1(int value) {
        mcc$param1 = value;
    }

    public int getParticleParam2() {
        return mcc$param2;
    }

    public void setParticleParam2(int value) {
        mcc$param2 = value;
    }

    private net.minecraft.world.item.alchemy.PotionContents mcc$contents() {
        return net.minecraft.world.item.alchemy.PotionContents.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, mcc$saved().get("potion_contents")).result()
                .orElse(net.minecraft.world.item.alchemy.PotionContents.EMPTY);
    }

    @Override
    protected void writeEntityToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        if (mcc$cloud() != null && mcc$ownTag(tag)) return;
        if (mcc$cloud() != null) {
            var saved = mcc$saved();
            mcc$writeKept(tag, "Age", "Duration", "WaitTime", "ReapplicationDelay", "DurationOnUse", "RadiusOnUse", "RadiusPerTick", "Radius");
            ownerUniqueId = saved.hasUUID("Owner") ? saved.getUUID("Owner") : null;
            if (mcc$potionType == null) mcc$potionType = PotionType.mcc$of(mcc$contents().potion().orElse(null));
        } else {
            tag.setInteger("Age", mcc$get$ticksExisted(this));
            tag.setInteger("Duration", mcc$duration);
            tag.setInteger("WaitTime", waitTime);
            tag.setInteger("ReapplicationDelay", reapplicationDelay);
            tag.setInteger("DurationOnUse", durationOnUse);
            tag.setFloat("RadiusOnUse", radiusOnUse);
            tag.setFloat("RadiusPerTick", radiusPerTick);
            tag.setFloat("Radius", getRadius());
        }
        tag.setString("Particle", getParticle().getParticleName());
        tag.setInteger("ParticleParam1", mcc$param1);
        tag.setInteger("ParticleParam2", mcc$param2);
        if (ownerUniqueId != null) tag.setUniqueId("OwnerUUID", ownerUniqueId);
        if (mcc$colorExplicit) tag.setInteger("Color", getColor());
        var id = mcc$potionType == null || mcc$potionType == legacyconnector.v1_12_2.net.minecraft.init.PotionTypes.EMPTY ? null : PotionType.REGISTRY.getNameForObject(mcc$potionType);
        if (id != null) tag.setString("Potion", id.toString());
        var own = mcc$get$effects(this);
        if (own.isEmpty()) return;
        var list = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList();
        for (PotionEffect e : own) list.appendTag(e.writeCustomPotionEffectToNBT(new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound()));
        tag.setTag("Effects", list);
    }

    @Override
    protected void readEntityFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
        if (mcc$cloud() != null && mcc$ownTag(tag)) return;
        // a save of the layer's own from before had none of this
        if (mcc$ownTag(tag) && !tag.hasKey("Duration")) return;
        ownerUniqueId = tag.hasUniqueId("OwnerUUID") ? tag.getUniqueId("OwnerUUID") : null;
        if (mcc$cloud() != null) {
            mcc$reload(saved -> {
                for (String key : new String[] {"Age", "Duration", "WaitTime", "ReapplicationDelay", "DurationOnUse"}) saved.putInt(key, tag.getInteger(key));
                for (String key : new String[] {"RadiusOnUse", "RadiusPerTick", "Radius"}) saved.putFloat(key, tag.getFloat(key));
                if (ownerUniqueId == null) saved.remove("Owner");
                else saved.putUUID("Owner", ownerUniqueId);
            });
        } else {
            mcc$set$ticksExisted(this, tag.getInteger("Age"));
            waitTime = tag.getInteger("WaitTime");
            reapplicationDelay = tag.getInteger("ReapplicationDelay");
            durationOnUse = tag.getInteger("DurationOnUse");
            radiusOnUse = tag.getFloat("RadiusOnUse");
            radiusPerTick = tag.getFloat("RadiusPerTick");
        }
        mcc$duration = tag.getInteger("Duration");
        mcc$radius = tag.getFloat("Radius");
        if (tag.hasKey("Particle", 8)) {
            var particle = EnumParticleTypes.getByName(tag.getString("Particle"));
            if (particle != null) {
                setParticle(particle);
                setParticleParam1(tag.getInteger("ParticleParam1"));
                setParticleParam2(tag.getInteger("ParticleParam2"));
            }
        }
        if (tag.hasKey("Color", 99)) setColor(tag.getInteger("Color"));
        if (tag.hasKey("Potion", 8)) setPotion(legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.getPotionTypeFromNBT(tag));
        if (!tag.hasKey("Effects", 9)) return;
        var list = tag.getTagList("Effects", 10);
        java.util.List<PotionEffect> own = new java.util.ArrayList<>();
        for (int i = 0; i < list.tagCount(); i++) {
            var e = PotionEffect.readCustomPotionEffectFromNBT(list.getCompoundTagAt(i));
            if (e != null) own.add(e);
        }
        mcc$set$effects(this, own);
    }
}
