package org.kylepitcock.legacyconnector.v1_18_2.client;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;

/**
 * Forge 37 to 40's {@code net.minecraftforge.client.RenderProperties}: the client render properties an item, block or mob effect registered in
 * its {@code initializeClient}. Forge 41 moved them to {@code IClientItemExtensions.of} and friends (stage B renames the 1.18.2 property
 * interfaces onto those), and NeoForge 1.21.1 still fills them from each object's {@code initializeClient}, so the lookups answer the same objects.
 */
public final class RenderProperties1182 {
    private RenderProperties1182() {}

    public static IClientItemExtensions get(ItemStack stack) {
        return IClientItemExtensions.of(stack);
    }

    public static IClientItemExtensions get(Item item) {
        return IClientItemExtensions.of(item);
    }

    public static IClientBlockExtensions get(BlockState state) {
        return IClientBlockExtensions.of(state);
    }

    public static IClientBlockExtensions get(Block block) {
        return IClientBlockExtensions.of(block);
    }

    /** The renderer a 1.18.2 effect registered ({@link EffectRenderer1182} is its client extensions), or {@link EffectRenderer1182#DUMMY}. */
    public static EffectRenderer1182 getEffectRenderer(MobEffectInstance effect) {
        return effect == null ? EffectRenderer1182.DUMMY : renderer(IClientMobEffectExtensions.of(effect));
    }

    public static EffectRenderer1182 getEffectRenderer(MobEffect effect) {
        return effect == null ? EffectRenderer1182.DUMMY : renderer(IClientMobEffectExtensions.of(effect));
    }

    private static EffectRenderer1182 renderer(IClientMobEffectExtensions ext) {
        return ext instanceof EffectRenderer1182 r ? r : EffectRenderer1182.DUMMY;
    }
}
