package legacyconnector.v1_6_4.facade.net.minecraft.util;

/** Facade of the 1.7.10 shim's {@code DamageSource} for 1.5.2 mods: the death message as a string. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class DamageSource {
    private DamageSource() {}

    /** {@code getDeathMessage(victim)}: the (translated) text of the death message; 1.7.10 returns a chat component. */
    public static String getDeathMessage(legacyconnector.v1_7_10.net.minecraft.util.DamageSource self,
            legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase victim) {
        return self.getDeathMessage(victim).getUnformattedText();
    }

    /**
     * 1.6.4 {@code super.getDeathMessage(victim)} in a mod's damage source (the override returns a {@code ChatMessageComponent}): the base message of
     * the 1.7.10 shim as a 1.6.4 component. Only super calls come here; other calls go through the call rule of forward/1.6.4/member-manual.tsv.
     */
    public static legacyconnector.v1_6_4.net.minecraft.util.ChatMessageComponent mcc$super$getDeathMessage(legacyconnector.v1_7_10.net.minecraft.util.DamageSource self,
            legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase victim) {
        return legacyconnector.v1_6_4.forward.Forward164.deathMessage(self, victim);
    }
}
