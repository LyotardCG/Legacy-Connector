package legacyconnector.v1_6_4.facade.forestry.api.apiculture;

/** Facade of the bridged Forestry API's {@code IBeeRoot} for 1.4.7 and 1.5.2 mods (1.4.7: {@code IBeeInterface}). See {@code Hierarchy.facadeOf}. Never instantiated. */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class IBeeRoot {
    private IBeeRoot() {}

    public static boolean isBee(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        return self.isMember(stack);
    }

    public static legacyconnector.v1_7_10.forestry.api.apiculture.IBee getBee(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self,
            legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        return self.getMember(stack);
    }

    /** 1.5.2 named the player; the profile of the player of that name in the world, else the offline one. No name: the common tracker. */
    public static legacyconnector.v1_7_10.forestry.api.apiculture.IApiaristTracker getBreedingTracker(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self,
            legacyconnector.v1_7_10.net.minecraft.world.World world, String player) {
        if (player == null) return self.getBreedingTracker(world, (com.mojang.authlib.GameProfile) null);
        var online = world == null ? null : world.getPlayerEntityByName(player);
        return self.getBreedingTracker(world, online != null ? online.getGameProfile() : legacyconnector.v1_6_4.forward.Forward164.profile(player));
    }

    // 1.4.7's IBreedingManager, whose methods 1.5.2 moved here under shorter names

    /** 1.4.7: the tracker of the player of that name ("__COMMON_": the world's common one). */
    public static legacyconnector.v1_7_10.forestry.api.apiculture.IApiaristTracker getApiaristTracker(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self,
            legacyconnector.v1_7_10.net.minecraft.world.World world, String player) {
        return getBreedingTracker(self, world, "__COMMON_".equals(player) ? null : player);
    }

    public static int getBeeSpeciesCount(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self) {
        return self.getSpeciesCount();
    }

    public static void registerBeeTemplate(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self, legacyconnector.v1_7_10.forestry.api.genetics.IAllele[] template) {
        self.registerTemplate(template);
    }

    public static void registerBeeTemplate(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self, String identifier,
            legacyconnector.v1_7_10.forestry.api.genetics.IAllele[] template) {
        self.registerTemplate(identifier, template);
    }

    public static legacyconnector.v1_7_10.forestry.api.genetics.IAllele[] getBeeTemplate(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self, String identifier) {
        return self.getTemplate(identifier);
    }

    public static legacyconnector.v1_7_10.forestry.api.genetics.IAllele[] getDefaultBeeTemplate(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self) {
        return self.getDefaultTemplate();
    }

    public static void registerBeeMutation(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self, legacyconnector.v1_7_10.forestry.api.apiculture.IBeeMutation mutation) {
        self.registerMutation(mutation);
    }

    public static void blacklistBeeSpecies(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self, String uid) {
        legacyconnector.v1_7_10.forestry.api.genetics.AlleleManager.alleleRegistry.blacklistAllele(uid);
    }

    public static java.util.ArrayList getBeeSpeciesBlacklist(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self) {
        return new java.util.ArrayList(legacyconnector.v1_7_10.forestry.api.genetics.AlleleManager.alleleRegistry.getAlleleBlacklist());
    }

    public static boolean isBlacklisted(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self, String uid) {
        return legacyconnector.v1_7_10.forestry.api.genetics.AlleleManager.alleleRegistry.isBlacklisted(uid);
    }
}
