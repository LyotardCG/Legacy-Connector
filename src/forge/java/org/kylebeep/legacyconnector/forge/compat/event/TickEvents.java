package org.kylebeep.legacyconnector.forge.compat.event;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * NeoForge 1.21.1's split tick events (ServerTickEvent.Pre/Post, ...), rebuilt on Forge 1.20.1's phased {@link TickEvent}s so the ported
 * bridges keep their listeners as they are. {@link #install()} relays Forge's events onto these, on the game bus.
 */
public final class TickEvents {
    private TickEvents() {}

    private static boolean installed;

    public static synchronized void install() {
        if (installed) return;
        installed = true;
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener((TickEvent.ServerTickEvent e) -> bus.post(e.phase == TickEvent.Phase.START
                ? new ServerTickEvent.Pre(e.getServer()) : new ServerTickEvent.Post(e.getServer())));
        bus.addListener((TickEvent.LevelTickEvent e) -> bus.post(e.phase == TickEvent.Phase.START
                ? new LevelTickEvent.Pre(e.level) : new LevelTickEvent.Post(e.level)));
        bus.addListener((TickEvent.PlayerTickEvent e) -> bus.post(e.phase == TickEvent.Phase.START
                ? new PlayerTickEvent.Pre(e.player) : new PlayerTickEvent.Post(e.player)));
        // shortcut: Forge 1.20.1 has no per-entity tick event; living entities' tick event stands in for both phases (Post runs before the
        // tick, not after) and other entities get none. Add an Entity.tick mixin if a mod's non-living entity hook or post-tick order matters.
        bus.addListener((LivingEvent.LivingTickEvent e) -> {
            var pre = new EntityTickEvent.Pre(e.getEntity());
            if (bus.post(pre)) {
                e.setCanceled(true);
                return;
            }
            bus.post(new EntityTickEvent.Post(e.getEntity()));
        });
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) Client.install();
    }

    private static final class Client {
        static void install() {
            var bus = MinecraftForge.EVENT_BUS;
            bus.addListener((TickEvent.ClientTickEvent e) -> bus.post(e.phase == TickEvent.Phase.START ? new ClientTickEvent.Pre() : new ClientTickEvent.Post()));
            bus.addListener((TickEvent.RenderTickEvent e) -> bus.post(e.phase == TickEvent.Phase.START
                    ? new RenderFrameEvent.Pre(e.renderTickTime) : new RenderFrameEvent.Post(e.renderTickTime)));
        }
    }

    // the holder classes below mirror NeoForge's names; each has Pre and Post
    public static class ServerTickEvent extends Event {
        private final MinecraftServer server;
        ServerTickEvent(MinecraftServer server) { this.server = server; }
        public MinecraftServer getServer() { return server; }
        public static class Pre extends ServerTickEvent { public Pre(MinecraftServer s) { super(s); } }
        public static class Post extends ServerTickEvent { public Post(MinecraftServer s) { super(s); } }
    }

    public static class LevelTickEvent extends Event {
        private final Level level;
        LevelTickEvent(Level level) { this.level = level; }
        public Level getLevel() { return level; }
        public static class Pre extends LevelTickEvent { public Pre(Level l) { super(l); } }
        public static class Post extends LevelTickEvent { public Post(Level l) { super(l); } }
    }

    public static class PlayerTickEvent extends Event {
        private final Player player;
        PlayerTickEvent(Player player) { this.player = player; }
        public Player getEntity() { return player; }
        public static class Pre extends PlayerTickEvent { public Pre(Player p) { super(p); } }
        public static class Post extends PlayerTickEvent { public Post(Player p) { super(p); } }
    }

    public static class EntityTickEvent extends Event {
        private final Entity entity;
        EntityTickEvent(Entity entity) { this.entity = entity; }
        public Entity getEntity() { return entity; }
        @Cancelable
        public static class Pre extends EntityTickEvent { public Pre(Entity e) { super(e); } }
        public static class Post extends EntityTickEvent { public Post(Entity e) { super(e); } }
    }

    public static class ClientTickEvent extends Event {
        public static class Pre extends ClientTickEvent {}
        public static class Post extends ClientTickEvent {}
    }

    public static class RenderFrameEvent extends Event {
        private final float partialTick;
        RenderFrameEvent(float partialTick) { this.partialTick = partialTick; }
        public float getPartialTick() { return partialTick; }
        public static class Pre extends RenderFrameEvent { public Pre(float t) { super(t); } }
        public static class Post extends RenderFrameEvent { public Post(float t) { super(t); } }
    }
}
