package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 1.19.2's {@code IndirectEntityDamageSource} (removed in 1.19.4): a projectile or similar ({@link #getDirectEntity()}) fired by an owner
 * ({@link #getEntity()}, may be null). Stage C renames the class to this one.
 */
public class LegacyIndirectEntityDamageSource1192 extends LegacyEntityDamageSource1192 {
    @Nullable
    private final Entity owner;

    public LegacyIndirectEntityDamageSource1192(String msgId, Entity direct, @Nullable Entity owner) {
        this(msgId, Damage1192.keyFor(msgId), direct, owner, false);
    }

    LegacyIndirectEntityDamageSource1192(String msgId, ResourceKey<DamageType> key, Entity direct, @Nullable Entity owner, boolean vanilla) {
        super(msgId, key, direct, owner, vanilla);
        this.owner = owner;
    }

    @Override
    public Component getLocalizedDeathMessage(LivingEntity dead) {
        Component by = owner == null ? entity.getDisplayName() : owner.getDisplayName();
        ItemStack item = owner instanceof LivingEntity living ? living.getMainHandItem() : ItemStack.EMPTY;
        String base = "death.attack." + legacyMsgId;
        return !item.isEmpty() && item.has(DataComponents.CUSTOM_NAME)
                ? Component.translatable(base + ".item", dead.getDisplayName(), by, item.getDisplayName())
                : Component.translatable(base, dead.getDisplayName(), by);
    }
}
