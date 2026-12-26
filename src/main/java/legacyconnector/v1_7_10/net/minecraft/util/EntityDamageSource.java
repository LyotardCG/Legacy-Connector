package legacyconnector.v1_7_10.net.minecraft.util;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;

public class EntityDamageSource extends DamageSource {
    protected Entity damageSourceEntity;

    public EntityDamageSource(String type, Entity source) {
        super(type);
        this.damageSourceEntity = source;
        org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesWorld.damageSource(this, type, source); // 1.7.10 coremods hooked the end of the constructor
    }

    @Override
    public Entity getEntity() {
        return damageSourceEntity;
    }

    /** A mob's hit counts the difficulty and a player's does not, by the entity that hits (an arrow's does not either), whatever setDifficultyScaled said. */
    @Override
    public boolean isDifficultyScaled() {
        return damageSourceEntity instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase
                && !(damageSourceEntity instanceof legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer);
    }

    /** "death.attack.&lt;type&gt;" naming the victim and the attacker (1.7.10 also named a renamed held item with the ".item" variant). */
    @Override
    public IChatComponent getDeathMessage(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase victim) {
        Entity attacker = getEntity();
        String key = "death.attack." + damageType;
        if (attacker == null) return super.getDeathMessage(victim);
        return new ChatComponentTranslation(key, victim.getFormattedCommandSenderName(), attacker.getFormattedCommandSenderName());
    }
}
