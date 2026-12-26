package legacyconnector.v1_7_10.net.minecraftforge.event.entity.player;

import java.util.ArrayList;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Cancelable;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.util.DamageSource;

/** A player died and is about to drop {@link #drops} (graves and soulbound mods change them). */
@Cancelable
public class PlayerDropsEvent extends legacyconnector.v1_7_10.net.minecraftforge.event.entity.living.LivingDropsEvent {
    public final EntityPlayer entityPlayer;

    /** The looting level is that of a player who killed this one. */
    public PlayerDropsEvent(EntityPlayer entity, DamageSource source, ArrayList<EntityItem> drops, boolean recentlyHit) {
        super(entity, source, drops, source.getEntity() instanceof EntityPlayer killer
                ? legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentHelper.getLootingModifier(killer) : 0, recentlyHit, 0);
        this.entityPlayer = entity;
    }
}
