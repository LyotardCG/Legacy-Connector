package org.kylepitcock.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_6_4.net.minecraft.network.packet.Packet10Flying;
import legacyconnector.v1_7_10.net.minecraft.network.NetHandlerPlayServer;
import org.junit.jupiter.api.Test;

/**
 * A 1.6.4 mod's handler subclass that overrides handleFlying wraps the host's handling of the movement packet: code before its super call runs
 * before it, code after after it (Smart Moving 14.6 turns its hunger batch on and off around it). An override without super swallows the
 * packet; a failing one leaves it to the host once.
 */
class HandlerOverrides164Test {
    static final List<String> LOG = new ArrayList<>();

    static class Wrapping extends NetHandlerPlayServer {
        Wrapping() {
            super(null, null, null);
        }

        @Override
        public void handleFlying(Packet10Flying packet) {
            LOG.add("before");
            super.handleFlying(packet);
            LOG.add("after");
        }
    }

    static class Swallowing extends NetHandlerPlayServer {
        Swallowing() {
            super(null, null, null);
        }

        @Override
        public void handleFlying(Packet10Flying packet) {
            LOG.add("swallowed");
        }
    }

    static class Failing extends NetHandlerPlayServer {
        Failing() {
            super(null, null, null);
        }

        @Override
        public void handleFlying(Packet10Flying packet) {
            throw new IllegalStateException("mod bug");
        }
    }

    @Test
    void theOverrideWrapsTheHostsHandling() {
        LOG.clear();
        var h = new Wrapping();
        var packet = new Packet10Flying(true);
        HandlerOverrides164.dispatch(packet, () -> LOG.add("host"), () -> h.handleFlying(packet));
        assertEquals(List.of("before", "host", "after"), LOG);
        assertFalse(HandlerOverrides164.reentering(), "the reentry mark is cleared");
    }

    @Test
    void anOverrideWithoutSuperSwallowsThePacket() {
        LOG.clear();
        var h = new Swallowing();
        var packet = new Packet10Flying(true);
        HandlerOverrides164.dispatch(packet, () -> LOG.add("host"), () -> h.handleFlying(packet));
        assertEquals(List.of("swallowed"), LOG);
    }

    @Test
    void aFailingOverrideLeavesThePacketToTheHostOnce() {
        LOG.clear();
        var h = new Failing();
        var packet = new Packet10Flying(true);
        HandlerOverrides164.dispatch(packet, () -> LOG.add("host"), () -> h.handleFlying(packet));
        assertEquals(List.of("host"), LOG);
    }

    @Test
    void aSuperCallWithAnotherPacketDoesNotRunTheHost() {
        LOG.clear();
        var packet = new Packet10Flying(true);
        HandlerOverrides164.dispatch(packet, () -> LOG.add("host"), () -> new NetHandlerPlayServer(null, null, null).handleFlying(new Packet10Flying(false)));
        assertEquals(List.of(), LOG);
    }

    @Test
    void onlySubclassesThatOverrideAreDispatched() {
        assertTrue(HandlerOverrides164.overridesFlying(Wrapping.class));
        assertFalse(HandlerOverrides164.overridesFlying(NetHandlerPlayServer.class));
    }

    static class Digging extends NetHandlerPlayServer {
        Digging() {
            super(null, null, null);
        }

        @Override
        public void handleBlockDig(legacyconnector.v1_6_4.net.minecraft.network.packet.Packet14BlockDig packet) {
            LOG.add("dig " + packet.status);
            super.handleBlockDig(packet);
        }
    }

    @Test
    void theTableFindsEveryOverriddenPacketMethod() {
        assertTrue(HandlerOverrides164.overrides(Digging.class, HandlerOverrides164.Method.DIG));
        assertFalse(HandlerOverrides164.overrides(Digging.class, HandlerOverrides164.Method.FLYING));
        assertTrue(HandlerOverrides164.overrides(Wrapping.class, HandlerOverrides164.Method.FLYING));
        for (HandlerOverrides164.Method m : HandlerOverrides164.Method.values()) {
            assertFalse(HandlerOverrides164.overrides(NetHandlerPlayServer.class, m), m + ": the shim declares it itself");
        }
    }

    @Test
    void modernPacketsBecomeTheOnesA164ClientSent() throws Exception {
        var dig = new net.minecraft.network.protocol.game.ServerboundPlayerActionPacket(
                net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, new net.minecraft.core.BlockPos(3, 64, -7),
                net.minecraft.core.Direction.EAST);
        assertEquals(HandlerOverrides164.Method.DIG, HandlerOverrides164.methodOf(dig));
        var legacy = (legacyconnector.v1_6_4.net.minecraft.network.packet.Packet14BlockDig) HandlerOverrides164.legacyOf(null, dig);
        assertEquals(List.of(0, 3, 64, -7, 5), List.of(legacy.status, legacy.xPosition, legacy.yPosition, legacy.zPosition, legacy.face));
        var drop = (legacyconnector.v1_6_4.net.minecraft.network.packet.Packet14BlockDig) HandlerOverrides164.legacyOf(null,
                new net.minecraft.network.protocol.game.ServerboundPlayerActionPacket(
                        net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.DROP_ITEM, net.minecraft.core.BlockPos.ZERO,
                        net.minecraft.core.Direction.DOWN));
        assertEquals(4, drop.status);
        assertEquals(null, HandlerOverrides164.legacyOf(null, new net.minecraft.network.protocol.game.ServerboundPlayerActionPacket(
                net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, net.minecraft.core.BlockPos.ZERO,
                net.minecraft.core.Direction.DOWN)), "1.6.4 had no off hand");
        assertEquals(2, ((legacyconnector.v1_6_4.net.minecraft.network.packet.Packet16BlockItemSwitch) HandlerOverrides164.legacyOf(null,
                new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(2))).id);
        assertEquals(7, ((legacyconnector.v1_6_4.net.minecraft.network.packet.Packet101CloseWindow) HandlerOverrides164.legacyOf(null,
                new net.minecraft.network.protocol.game.ServerboundContainerClosePacket(7))).windowId);
        var enchant = (legacyconnector.v1_6_4.net.minecraft.network.packet.Packet108EnchantItem) HandlerOverrides164.legacyOf(null,
                new net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket(4, 2));
        assertEquals(List.of(4, 2), List.of(enchant.windowId, enchant.enchantment));
        var input = (legacyconnector.v1_6_4.net.minecraft.network.packet.Packet27PlayerInput) HandlerOverrides164.legacyOf(null,
                new net.minecraft.network.protocol.game.ServerboundPlayerInputPacket(0.5F, -1F, true, false));
        assertEquals(List.of(0.5F, -1F, true, false), List.of(input.func_111010_d(), input.func_111012_f(), input.func_111013_g(), input.func_111011_h()));
        assertEquals(4, HandlerOverrides164.actionState(net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_SPRINTING));
        assertEquals(-1, HandlerOverrides164.actionState(net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
    }

    @Test
    void aDigOverrideWrapsTheHostsDigging() {
        LOG.clear();
        var h = new Digging();
        var packet = new legacyconnector.v1_6_4.net.minecraft.network.packet.Packet14BlockDig(0, 1, 2, 3, 1);
        HandlerOverrides164.dispatch(packet, () -> LOG.add("host"), () -> h.handleBlockDig(packet));
        assertEquals(List.of("dig 0", "host"), LOG);
    }
}
