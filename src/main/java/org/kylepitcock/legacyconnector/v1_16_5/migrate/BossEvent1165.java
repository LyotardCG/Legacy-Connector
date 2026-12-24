package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.world.BossEvent;

/**
 * 1.16's boss bar packet, {@code new ClientboundBossEventPacket(operation, bossEvent)}: 1.17 made the operation enum private and builds the packet with a
 * factory per operation. {@link Operation} stands in for the enum (the loader renames {@code ClientboundBossEventPacket$Operation} to it) and
 * {@link #packet} picks the factory. 1.16's client boss bar was built from an ADD packet ({@code LerpingBossEvent(packet)}); 1.17 takes the values,
 * which {@link #id} ... {@link #createWorldFog} read back from the packet ({@code dispatch}).
 */
public final class BossEvent1165 {
    private BossEvent1165() {}

    /** 1.16's {@code ClientboundBossEventPacket.Operation}, in 1.16's order (mods switch on the ordinal). */
    public enum Operation {
        ADD, REMOVE, UPDATE_PCT, UPDATE_NAME, UPDATE_STYLE, UPDATE_PROPERTIES
    }

    public static ClientboundBossEventPacket packet(Operation operation, BossEvent event) {
        return switch (operation) {
            case ADD -> ClientboundBossEventPacket.createAddPacket(event);
            case REMOVE -> ClientboundBossEventPacket.createRemovePacket(event.getId());
            case UPDATE_PCT -> ClientboundBossEventPacket.createUpdateProgressPacket(event);
            case UPDATE_NAME -> ClientboundBossEventPacket.createUpdateNamePacket(event);
            case UPDATE_STYLE -> ClientboundBossEventPacket.createUpdateStylePacket(event);
            case UPDATE_PROPERTIES -> ClientboundBossEventPacket.createUpdatePropertiesPacket(event);
        };
    }

    /** The values of a packet (all of them for an ADD packet, the id and the changed ones for the others). */
    private static final class Values implements ClientboundBossEventPacket.Handler {
        UUID id;
        Component name = Component.empty();
        float progress;
        BossEvent.BossBarColor color = BossEvent.BossBarColor.WHITE;
        BossEvent.BossBarOverlay overlay = BossEvent.BossBarOverlay.PROGRESS;
        boolean darkenScreen;
        boolean playMusic;
        boolean createWorldFog;

        @Override
        public void add(UUID id, Component name, float progress, BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay, boolean darken, boolean music, boolean fog) {
            this.id = id;
            this.name = name;
            this.progress = progress;
            this.color = color;
            this.overlay = overlay;
            this.darkenScreen = darken;
            this.playMusic = music;
            this.createWorldFog = fog;
        }

        @Override
        public void remove(UUID id) {
            this.id = id;
        }

        @Override
        public void updateProgress(UUID id, float progress) {
            this.id = id;
            this.progress = progress;
        }

        @Override
        public void updateName(UUID id, Component name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public void updateStyle(UUID id, BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay) {
            this.id = id;
            this.color = color;
            this.overlay = overlay;
        }

        @Override
        public void updateProperties(UUID id, boolean darken, boolean music, boolean fog) {
            this.id = id;
            this.darkenScreen = darken;
            this.playMusic = music;
            this.createWorldFog = fog;
        }
    }

    private static Values values(ClientboundBossEventPacket packet) {
        Values v = new Values();
        packet.dispatch(v);
        return v;
    }

    public static UUID id(ClientboundBossEventPacket packet) {
        return values(packet).id;
    }

    public static Component name(ClientboundBossEventPacket packet) {
        return values(packet).name;
    }

    public static float progress(ClientboundBossEventPacket packet) {
        return values(packet).progress;
    }

    public static BossEvent.BossBarColor color(ClientboundBossEventPacket packet) {
        return values(packet).color;
    }

    public static BossEvent.BossBarOverlay overlay(ClientboundBossEventPacket packet) {
        return values(packet).overlay;
    }

    public static boolean darkenScreen(ClientboundBossEventPacket packet) {
        return values(packet).darkenScreen;
    }

    public static boolean playMusic(ClientboundBossEventPacket packet) {
        return values(packet).playMusic;
    }

    public static boolean createWorldFog(ClientboundBossEventPacket packet) {
        return values(packet).createWorldFog;
    }
}
