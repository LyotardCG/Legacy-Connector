package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;

/** Explosion members of 1.20.1 that 1.21.1 hides: a subclass written against Forge's Explosion (and its packet) calls them. */
public final class ExplosionCompat {
    private ExplosionCompat() {}

    /** {@code Explosion.getDamageSource()}: 1.21.1 keeps the source in a private field only (opened by the access transformer). */
    public static DamageSource getDamageSource(Explosion explosion) {
        return explosion.damageSource;
    }

    /** {@code Explosion.addBlockDrops(drops, stack, pos)} (private static in 1.20.1): 1.21.1 names it addOrAppendStack and takes a List. */
    public static void addBlockDrops(ObjectArrayList<Pair<ItemStack, BlockPos>> drops, ItemStack stack, BlockPos pos) {
        Explosion.addOrAppendStack(drops, stack, pos);
    }

    /**
     * A 1.20.1 packet subclass reads and writes through a plain buffer ({@code super(buf)}, {@code super.write(buf)}); 1.21.1's explosion
     * packet wants the registry-aware one. The same bytes, seen through a registry-aware wrapper (indices are shared with the original).
     */
    public static RegistryFriendlyByteBuf registryBuf(FriendlyByteBuf buf) {
        return buf instanceof RegistryFriendlyByteBuf r ? r : new RegistryFriendlyByteBuf(buf, MigrateContext.registries());
    }
}
