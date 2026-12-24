package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * Values a 1.20.1 mixin handler captured from its target's parameters, where 1.21.1 passes them in another form (the loader's {@code InjectionRepair}
 * converts them back on entry to the handler).
 */
public final class RetypedCaptures1201 {
    private RetypedCaptures1201() {}

    /** A skull owner: 1.20.1 passed the {@code GameProfile} (null for none), 1.21.1 a {@code ResolvableProfile} holding it. */
    public static GameProfile gameProfile(ResolvableProfile profile) {
        return profile == null ? null : profile.gameProfile();
    }

    /** A recipe's lookup provider as the registry access 1.20.1 passed: the provider itself in a running game, else the empty access. */
    public static net.minecraft.core.RegistryAccess registryAccess(net.minecraft.core.HolderLookup.Provider provider) {
        return provider instanceof net.minecraft.core.RegistryAccess access ? access : net.minecraft.core.RegistryAccess.EMPTY;
    }
}
