package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MixinTargetCompat;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** The places 1.16 hooks move to (mixin-targets.tsv) are there in the 1.21.1 classes, as often and in the order the rows say. */
class HookPoints1165Test {
    /** The calls of {@code called} in every method {@code method} of a game class. */
    private static List<String> calls(String owner, String method, String called) throws IOException {
        ClassNode node = new ClassNode();
        try (var in = HookPoints1165Test.class.getClassLoader().getResourceAsStream(owner + ".class")) {
            assertNotNull(in, owner);
            new ClassReader(in).accept(node, 0);
        }
        List<String> out = new ArrayList<>();
        node.methods.stream().filter(m -> m.name.equals(method)).forEach(m -> {
            for (var i : m.instructions) if (i instanceof MethodInsnNode c && c.name.equals(called)) out.add(c.owner + c.desc);
        });
        return out;
    }

    @Test
    void theCallsAreThere() throws IOException {
        String stack = "net/minecraft/world/item/ItemStack", client = "net/minecraft/client/";
        assertEquals(List.of(stack + "(I)L" + stack + ";", stack + "(I)L" + stack + ";"),
                calls("net/minecraft/world/inventory/AbstractContainerMenu", "doClick", "copyWithCount"), "a dragged part, the creative copy");
        assertEquals(List.of("net/minecraft/server/level/ServerPlayer(Lnet/minecraft/core/BlockPos;D)Z"),
                calls("net/minecraft/server/level/ServerPlayerGameMode", "handleBlockBreakAction", "canInteractWithBlock"));
        assertEquals(List.of(client + "Options()I", client + "Options()I"), calls(client + "renderer/LevelRenderer", "setupRender", "getEffectiveRenderDistance"));
        assertEquals(List.of("net/minecraft/world/level/block/state/BlockState()Z"), calls(client + "renderer/LevelRenderer", "levelEvent", "isAir"));
        assertEquals(1, calls(client + "multiplayer/MultiPlayerGameMode", "useItemOn", "startPrediction").size());
        for (String m : List.of("handleMoveEntity", "handleTeleportEntity"))
            assertTrue(calls(client + "multiplayer/ClientPacketListener", m, "lerpTo").contains("net/minecraft/world/entity/Entity(DDDFFI)V"), m);
    }

    @Test
    void theHandlersCopyGetsTheCount() throws ReflectiveOperationException {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemStack slot = new ItemStack(Items.STONE, 3), copy = slot.copy();
        assertSame(copy, MixinTargetCompat.withCount(copy, slot, 64));
        assertEquals(64, copy.getCount());
        assertEquals(3, slot.getCount());
        assertEquals(3, MixinTargetCompat.withCount(slot, slot, 64).getCount(), "the slot's own stack is not grown");
        assertTrue(MixinTargetCompat.sameItem(slot, copy));
        assertFalse(MixinTargetCompat.sameItem(slot, new ItemStack(Items.DIRT)));
    }
}
