package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Rolls a loot table into the slots of a mod's own container (tile entity or cart). */
public final class LootFill1122 {
    private LootFill1122() {}

    /** Fills empty slots in random order; luck and looter come from the player when one opened the container. A seed of 0 is a random one. */
    public static void fill(ServerLevel level, ResourceLocation name, long seed, Vec3 at, EntityPlayer player, List<ItemStack> slots) {
        var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, name.mcc$modern()));
        var builder = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at);
        if (player != null && player.mcc$entity instanceof Player p) builder.withLuck(p.getLuck()).withParameter(LootContextParams.THIS_ENTITY, p);
        var params = builder.create(LootContextParamSets.CHEST);
        var items = seed == 0L ? table.getRandomItems(params) : table.getRandomItems(params, seed);
        List<Integer> empty = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) if (slots.get(i).isEmpty()) empty.add(i);
        var random = seed == 0L ? new Random() : new Random(seed);
        Collections.shuffle(empty, random);
        var spread = spread(items, empty.size(), random);
        int next = 0;
        for (var stack : spread) {
            if (next >= empty.size()) break;
            if (!stack.isEmpty()) slots.set(empty.get(next++), Stacks1122.fromModern(stack));
        }
    }

    /** 1.12.2's {@code LootTable.shuffleItems}: stacks of more than one are split at random while slots are free, then all are mixed. */
    static List<net.minecraft.world.item.ItemStack> spread(List<net.minecraft.world.item.ItemStack> rolled, int free, Random random) {
        List<net.minecraft.world.item.ItemStack> done = new ArrayList<>(), many = new ArrayList<>();
        for (var stack : rolled) if (!stack.isEmpty()) (stack.getCount() > 1 ? many : done).add(stack);
        free -= done.size();
        // as written there: the number of free slots is not counted down, the loop ends when no stack is left to split
        while (free > 0 && !many.isEmpty()) {
            var stack = many.remove(random.nextInt(many.size()));
            var part = stack.split(1 + random.nextInt(stack.getCount() / 2));
            (stack.getCount() > 1 && random.nextBoolean() ? many : done).add(stack);
            (part.getCount() > 1 && random.nextBoolean() ? many : done).add(part);
        }
        done.addAll(many);
        Collections.shuffle(done, random);
        return done;
    }
}
