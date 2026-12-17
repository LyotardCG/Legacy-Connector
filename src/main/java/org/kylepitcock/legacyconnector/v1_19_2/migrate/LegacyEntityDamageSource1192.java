package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 1.19.2's {@code EntityDamageSource} (removed in 1.19.4): stage C renames the class to this one, so {@code new EntityDamageSource("x", entity)} and a
 * mod's subclass keep working. The entity is the source's direct and causing entity, as it was.
 */
public class LegacyEntityDamageSource1192 extends LegacyDamageSource1192 {
    protected final Entity entity;
    private boolean isThorns;

    public LegacyEntityDamageSource1192(String msgId, Entity entity) {
        this(msgId, Damage1192.keyFor(msgId), entity, entity, false);
    }

    LegacyEntityDamageSource1192(String msgId, ResourceKey<DamageType> key, @Nullable Entity direct, @Nullable Entity causing, boolean vanilla) {
        super(msgId, key, direct, causing, vanilla);
        this.entity = direct;
    }

    public LegacyEntityDamageSource1192 setThorns() {
        isThorns = true;
        return this;
    }

    public boolean isThorns() {
        return isThorns;
    }

    @Override
    public Component getLocalizedDeathMessage(LivingEntity dead) {
        ItemStack item = entity instanceof LivingEntity living ? living.getMainHandItem() : ItemStack.EMPTY;
        String base = "death.attack." + legacyMsgId;
        return !item.isEmpty() && item.has(DataComponents.CUSTOM_NAME)
                ? Component.translatable(base + ".item", dead.getDisplayName(), entity.getDisplayName(), item.getDisplayName())
                : Component.translatable(base, dead.getDisplayName(), entity.getDisplayName());
    }

    @Override
    public boolean scalesWithDifficulty() {
        return entity instanceof LivingEntity && !(entity instanceof Player);
    }

    @Override
    public String toString() {
        return "EntityDamageSource (" + entity + ")";
    }
}
