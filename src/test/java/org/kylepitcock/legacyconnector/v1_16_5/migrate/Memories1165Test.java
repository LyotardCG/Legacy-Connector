package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Dynamic;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.16's VISIBLE_LIVING_ENTITIES list over 1.17's NearestVisibleLivingEntities memory. */
class Memories1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Brain<?> brain() {
        return Brain.provider(List.of(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES, MemoryModuleType.PATH), List.of())
                .makeBrain(new Dynamic<>(NbtOps.INSTANCE, new CompoundTag()));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    void aWrittenListIsStoredAsTheModernValueAndReadBackAsAList() {
        Brain<?> brain = brain();
        MemoryModuleType type = MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES;
        Memories1165.setMemory(brain, type, (Object) List.of());
        assertInstanceOf(NearestVisibleLivingEntities.class, brain.getMemory(type).orElseThrow(), "the game's behaviours read their own type");
        assertEquals(Optional.of(List.of()), Memories1165.getMemory(brain, type));
        assertTrue(Memories1165.isMemoryValue(brain, type, List.of()));

        Memories1165.setMemory(brain, type, Optional.empty());
        assertEquals(Optional.empty(), Memories1165.getMemory(brain, type));
        assertFalse(Memories1165.isMemoryValue(brain, type, List.of()));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    void theGamesValueReadsAsTheListItFinds() {
        Brain<?> brain = brain();
        brain.setMemory((MemoryModuleType) MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES, NearestVisibleLivingEntities.empty());
        assertEquals(Optional.of(List.of()), Memories1165.getMemory(brain, MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    void otherMemoriesPassThrough() {
        Brain<?> brain = brain();
        assertEquals(Optional.empty(), Memories1165.getMemory(brain, MemoryModuleType.PATH));
        assertEquals("x", Memories1165.fromLegacy("x"));
    }
}
