package legacyconnector.v1_12_2.net.minecraft.entity.projectile;

import java.util.HashSet;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/**
 * 1.12.2 arrow (plain or tipped with potion effects). {@code new EntityTippedArrow(world, shooter)} is a modern arrow; its effects are the
 * modern arrow's. A mod's subclass keeps its own effects and applies them on hit.
 */
public class EntityTippedArrow extends EntityArrow {
    private final Set<PotionEffect> customPotionEffects = new HashSet<>();
    private int mcc$color = -1;

    public EntityTippedArrow(World world) {
        super(world);
    }

    public EntityTippedArrow(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    public EntityTippedArrow(World world, EntityLivingBase shooter) {
        super(world, shooter);
    }

    protected EntityTippedArrow(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    private net.minecraft.world.entity.projectile.Arrow mcc$modernArrow() {
        return !mcc$hosted() && mcc$entity instanceof net.minecraft.world.entity.projectile.Arrow a ? a : null;
    }

    /** Takes the effects (and colour) of a tipped arrow item; a plain arrow item clears them. */
    public void setPotionEffect(ItemStack stack) {
        var modern = Stacks1122.toModern(stack);
        var effects = net.minecraft.world.item.alchemy.PotionUtils.getMobEffects(modern);
        var a = mcc$modernArrow();
        if (a != null) {
            for (var e : effects) a.addEffect(new net.minecraft.world.effect.MobEffectInstance(e));
            return;
        }
        if (modern.is(net.minecraft.world.item.Items.TIPPED_ARROW)) {
            mcc$take(modern);
        } else if (modern.is(net.minecraft.world.item.Items.ARROW)) {
            potion = legacyconnector.v1_12_2.net.minecraft.init.PotionTypes.EMPTY;
            customPotionEffects.clear();
            mcc$color = -1;
        }
    }

    public void addEffect(PotionEffect effect) {
        if (effect == null) return;
        var a = mcc$modernArrow();
        var modern = effect.mcc$toModern();
        if (a != null) {
            if (modern != null) a.addEffect(modern);
            return;
        }
        customPotionEffects.add(effect);
        mcc$color = legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.getPotionColorFromEffectList(legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.mergeEffects(potion, customPotionEffects));
    }

    public int getColor() {
        var a = mcc$modernArrow();
        return a != null ? a.getColor() : mcc$color;
    }

    /** The colour a tipped arrow item shows (its custom colour, else its effects' mix). */
    public static int getCustomColor(ItemStack stack) {
        var modern = Stacks1122.toModern(stack);
        var tag = modern.getTag();
        if (tag != null && tag.contains("CustomPotionColor", 99)) return tag.getInt("CustomPotionColor");
        return net.minecraft.world.item.alchemy.PotionUtils.getMobEffects(modern).isEmpty() ? -1 : net.minecraft.world.item.alchemy.PotionUtils.getColor(modern);
    }

    @Override
    protected void arrowHit(EntityLivingBase living) {
        super.arrowHit(living);
        if (potion != null) for (PotionEffect e : potion.getEffects()) {
            living.addPotionEffect(new PotionEffect(e.getPotion(), Math.max(e.getDuration() / 8, 1), e.getAmplifier(), e.getIsAmbient(), e.doesShowParticles()));
        }
        for (PotionEffect e : customPotionEffects) living.addPotionEffect(new PotionEffect(e));
    }

    @Override
    protected ItemStack getArrowStack() {
        var a = mcc$modernArrow();
        if (a != null) return Stacks1122.fromModern(org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.pickupItem(a));
        if (customPotionEffects.isEmpty() && potion == legacyconnector.v1_12_2.net.minecraft.init.PotionTypes.EMPTY) return new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.ARROW);
        return Stacks1122.fromModern(mcc$tipped());
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (mcc$modernArrow() != null && mcc$ownTag(tag)) return;
        if (mcc$modernArrow() != null) {
            customPotionEffects.clear();
            mcc$take(org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122.pickupItem(mcc$modernArrow()));
        }
        var id = potion == null || potion == legacyconnector.v1_12_2.net.minecraft.init.PotionTypes.EMPTY ? null : legacyconnector.v1_12_2.net.minecraft.potion.PotionType.REGISTRY.getNameForObject(potion);
        if (id != null) tag.setString("Potion", id.toString());
        if (fixedColor) tag.setInteger("Color", getColor());
        if (!customPotionEffects.isEmpty()) {
            var list = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList();
            for (PotionEffect e : customPotionEffects) list.appendTag(e.writeCustomPotionEffectToNBT(new NBTTagCompound()));
            tag.setTag("CustomPotionEffects", list);
        }
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (mcc$modernArrow() != null && mcc$ownTag(tag)) return;
        if (mcc$modernArrow() != null) customPotionEffects.clear();
        if (tag.hasKey("Potion", 8)) potion = legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.getPotionTypeFromNBT(tag);
        customPotionEffects.addAll(legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.getFullEffectsFromTag(tag));
        if (tag.hasKey("Color", 99)) setFixedColor(tag.getInteger("Color"));
        else refreshColor();
        if (mcc$modernArrow() == null) return;
        boolean plain = customPotionEffects.isEmpty() && (potion == null || potion == legacyconnector.v1_12_2.net.minecraft.init.PotionTypes.EMPTY);
        var item = plain ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW) : mcc$tipped();
        mcc$reload(saved -> saved.put("item", item.save(new net.minecraft.nbt.CompoundTag())));
    }

    private legacyconnector.v1_12_2.net.minecraft.potion.PotionType potion = legacyconnector.v1_12_2.net.minecraft.init.PotionTypes.EMPTY;
    private boolean fixedColor;

    private void refreshColor() {
        fixedColor = false;
        mcc$color = legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.getPotionColorFromEffectList(legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.mergeEffects(potion, customPotionEffects));
    }

    private void setFixedColor(int color) {
        fixedColor = true;
        mcc$color = color;
    }

    /** What the arrow in the game or an arrow item carries. */
    private void mcc$take(net.minecraft.world.item.ItemStack stack) {
        var tag = stack.getTag();
        potion = legacyconnector.v1_12_2.net.minecraft.potion.PotionType.mcc$of(net.minecraft.core.registries.BuiltInRegistries.POTION.wrapAsHolder(net.minecraft.world.item.alchemy.PotionUtils.getPotion(tag)));
        for (var e : net.minecraft.world.item.alchemy.PotionUtils.getCustomEffects(tag)) {
            var legacy = PotionEffect.mcc$fromModern(e);
            if (legacy != null) customPotionEffects.add(legacy);
        }
        if (tag != null && tag.contains("CustomPotionColor", 99)) setFixedColor(tag.getInt("CustomPotionColor"));
        else refreshColor();
    }

    private net.minecraft.world.item.ItemStack mcc$tipped() {
        var modern = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TIPPED_ARROW);
        java.util.List<net.minecraft.world.effect.MobEffectInstance> effects = new java.util.ArrayList<>();
        for (PotionEffect e : customPotionEffects) {
            var m = e.mcc$toModern();
            if (m != null) effects.add(m);
        }
        if (potion != null && potion != legacyconnector.v1_12_2.net.minecraft.init.PotionTypes.EMPTY && potion.mcc$modern() != null) net.minecraft.world.item.alchemy.PotionUtils.setPotion(modern, potion.mcc$modern().value());
        net.minecraft.world.item.alchemy.PotionUtils.setCustomEffects(modern, effects);
        if (fixedColor) modern.getOrCreateTag().putInt("CustomPotionColor", mcc$color);
        return modern;
    }
}
