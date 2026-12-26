package org.kylebeep.legacyconnector.forge.compat.event;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * NeoForge's BlockDropsEvent on Forge 1.20.1, which has no drops event: a global loot modifier
 * (data/forge/loot_modifiers/global_loot_modifiers.json) posts it on the Forge bus for every block loot roll.
 * The drops are item entities at the block, as NeoForge hands them out. Listeners may add, remove or replace them.
 */
public final class BlockDropsEvent extends Event {
    private final ServerLevel level;
    private final BlockPos pos;
    private final BlockState state;
    private final BlockEntity blockEntity;
    private final Entity breaker;
    private final ItemStack tool;
    private final List<ItemEntity> drops;

    public BlockDropsEvent(ServerLevel level, BlockPos pos, BlockState state, BlockEntity blockEntity, Entity breaker, ItemStack tool, List<ItemEntity> drops) {
        this.level = level;
        this.pos = pos;
        this.state = state;
        this.blockEntity = blockEntity;
        this.breaker = breaker;
        this.tool = tool;
        this.drops = drops;
    }

    public ServerLevel getLevel() { return level; }
    public BlockPos getPos() { return pos; }
    public BlockState getState() { return state; }
    public BlockEntity getBlockEntity() { return blockEntity; }
    public Entity getBreaker() { return breaker; }
    public ItemStack getTool() { return tool; }
    public List<ItemEntity> getDrops() { return drops; }

    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, "legacyconnector");

    static {
        SERIALIZERS.register("legacy_drops", () -> Modifier.CODEC);
    }

    public static void install(IEventBus modBus) {
        SERIALIZERS.register(modBus);
    }

    static final class Modifier extends LootModifier {
        static final Codec<Modifier> CODEC = RecordCodecBuilder.create(i -> codecStart(i).apply(i, Modifier::new));

        Modifier(LootItemCondition[] conditions) {
            super(conditions);
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
            BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
            var origin = context.getParamOrNull(LootContextParams.ORIGIN);
            if (state == null || origin == null) return loot; // not a block's drops
            ServerLevel level = context.getLevel();
            BlockPos pos = BlockPos.containing(origin);
            List<ItemEntity> drops = new ArrayList<>(loot.size());
            for (ItemStack stack : loot) drops.add(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack));
            ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
            MinecraftForge.EVENT_BUS.post(new BlockDropsEvent(level, pos, state, context.getParamOrNull(LootContextParams.BLOCK_ENTITY),
                    context.getParamOrNull(LootContextParams.THIS_ENTITY), tool == null ? ItemStack.EMPTY : tool, drops));
            ObjectArrayList<ItemStack> out = new ObjectArrayList<>(drops.size());
            for (ItemEntity e : drops) if (!e.getItem().isEmpty()) out.add(e.getItem());
            return out;
        }

        @Override
        public Codec<? extends IGlobalLootModifier> codec() {
            return CODEC;
        }
    }
}
