package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.FMLNetworkEvent;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.PlayerEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.gameevent.TickEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Posts 1.12.2's gameplay events on {@code MinecraftForge.EVENT_BUS} (FML's bus is the same one in 1.12) from the modern
 * events: ticks, players logging in and out, respawning and changing dimension, crafting and smelting, entities joining a
 * world, worlds loading, unloading and saving. Events nobody subscribed to are not built.
 */
public final class EventBridge1122 {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Events1122");
    private static boolean registered;
    private static final java.util.Map<Class<?>, Long> LAST_WARNING = new java.util.concurrent.ConcurrentHashMap<>();

    private EventBridge1122() {}

    private static legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.EventBus bus() {
        return MinecraftForge.EVENT_BUS;
    }

    /** The 1.12 numeric id of a dimension (the id {@link WorldBridge1122#dimensionId} gives its level). */
    public static int dimensionId(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> key) {
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        var level = server == null || key == null ? null : server.getLevel(key);
        return level != null ? WorldBridge1122.dimensionId(level) : legacyconnector.v1_12_2.net.minecraftforge.common.DimensionManager.mcc$idOf(key);
    }

    private static boolean wants(Class<? extends Event> type) {
        return MinecraftForge.EVENT_BUS.mcc$hasListeners(type);
    }

    /** Posts the event; a failing handler is logged (throttled by type) instead of breaking the modern tick. */
    private static boolean post(Event event) {
        try {
            return MinecraftForge.EVENT_BUS.post(event);
        } catch (RuntimeException | LinkageError e) {
            org.kylebeep.legacyconnector.core.degraded.Ledgers.swallowed("1.12.2 event " + event.getClass().getSimpleName() + " handler", null, e);
            long now = System.currentTimeMillis();
            Long last = LAST_WARNING.get(event.getClass());
            if (last == null || now - last > 60_000L) {
                LAST_WARNING.put(event.getClass(), now);
                LOG.warn("A 1.12.2 {} handler failed (repeats are logged once a minute): {}", event.getClass().getSimpleName(), e.toString(), e);
            }
            return false;
        }
    }

    /** Set while a legacy item's onBlockStartBreak runs, so the blocks it breaks do not start it again. */
    private static final ThreadLocal<Boolean> START_BREAK = ThreadLocal.withInitial(() -> false);

    static boolean postPickup(Event event) {
        return post(event);
    }

    static EntityPlayer player(net.minecraft.world.entity.player.Player p) {
        return EntityBridge1122.wrap(p) instanceof EntityPlayer player ? player : null;
    }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        IEventBus bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        // Forge 1.20.1 port: no WrittenBookRepairCommand1122 (it repaired data-component books; 1.20.1 books are plain tags)
        org.kylebeep.legacyconnector.core.LegacyArrowKnockback.register(bus);
        bus.addListener((net.minecraftforge.event.server.ServerStoppingEvent e) -> org.kylebeep.legacyconnector.core.event.ReflectiveEventBus.dropWaitingTicks());
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.ServerTickEvent.Pre e) -> {
            if (wants(TickEvent.ServerTickEvent.class)) MinecraftForge.EVENT_BUS.mcc$postTick(new TickEvent.ServerTickEvent(TickEvent.Phase.START));
        });
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.ServerTickEvent.Post e) -> {
            if (wants(TickEvent.ServerTickEvent.class)) MinecraftForge.EVENT_BUS.mcc$postTick(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
        });
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.LevelTickEvent.Pre e) -> worldTick(e.getLevel(), TickEvent.Phase.START));
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.LevelTickEvent.Post e) -> worldTick(e.getLevel(), TickEvent.Phase.END));
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.PlayerTickEvent.Pre e) -> playerTick(e.getEntity(), TickEvent.Phase.START));
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.PlayerTickEvent.Post e) -> {
            // EntityPlayerMP.onUpdate told the open container's listeners about changed slots (mods keep client-side counters from it)
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp)
                org.kylebeep.legacyconnector.v1_12_2.gui.ModernContainer1122.mcc$tickListeners(sp.containerMenu);
            playerTick(e.getEntity(), TickEvent.Phase.END);
        });

        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, (net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
            int strays = org.kylebeep.legacyconnector.v1_12_2.entity.AttributeView1122.removeStrayCopies(e.getEntity());
            if (strays > 0) LOG.info("Took {} leftover weapon modifier(s) off a player, saved by an older version", strays);
        });

        // and before both the channels of the other end, from its handshake
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, (net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp && sp.connection != null) {
                channelsKnown(sp.connection.getConnection(), Side.SERVER, legacyconnector.v1_12_2.net.minecraft.network.NetHandlerPlayServer.class);
            }
        });
        // FML posted the connection event just before the login event
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGH, (net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
            if (!wants(FMLNetworkEvent.ServerConnectionFromClientEvent.class)) return;
            if (!(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) || sp.connection == null
                    || !(player(sp) instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP mp)) return;
            post(new FMLNetworkEvent.ServerConnectionFromClientEvent(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP.mcc$get$connection(mp),
                    legacyconnector.v1_12_2.net.minecraft.network.NetworkManager.mcc$of(sp.connection.connection)));
        });
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.LOW, (net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (!wants(FMLNetworkEvent.ServerDisconnectionFromClientEvent.class)) return;
            if (!(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) || sp.connection == null
                    || !(player(sp) instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP mp)) return;
            post(new FMLNetworkEvent.ServerDisconnectionFromClientEvent(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP.mcc$get$connection(mp),
                    legacyconnector.v1_12_2.net.minecraft.network.NetworkManager.mcc$of(sp.connection.connection)));
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
            if (wants(PlayerEvent.PlayerLoggedInEvent.class) && player(e.getEntity()) != null) post(new PlayerEvent.PlayerLoggedInEvent(player(e.getEntity())));
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (wants(PlayerEvent.PlayerLoggedOutEvent.class) && player(e.getEntity()) != null) post(new PlayerEvent.PlayerLoggedOutEvent(player(e.getEntity())));
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e) -> {
            if (wants(PlayerEvent.PlayerRespawnEvent.class) && player(e.getEntity()) != null) post(new PlayerEvent.PlayerRespawnEvent(player(e.getEntity()), e.isEndConquered()));
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (!wants(PlayerEvent.PlayerChangedDimensionEvent.class) || player(e.getEntity()) == null) return;
            var server = e.getEntity().getServer();
            int from = dimension(server, e.getFrom()), to = dimension(server, e.getTo());
            // a legacy transfer posts it once its teleporter placed the player, as FML did
            Travel1122.whenPlaced(() -> post(new PlayerEvent.PlayerChangedDimensionEvent(player(e.getEntity()), from, to)));
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent e) -> {
            if (wants(PlayerEvent.ItemCraftedEvent.class) && player(e.getEntity()) != null) {
                post(new PlayerEvent.ItemCraftedEvent(player(e.getEntity()), Stacks1122.fromModern(e.getCrafting()), null));
            }
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerEvent.ItemSmeltedEvent e) -> {
            if (wants(PlayerEvent.ItemSmeltedEvent.class) && player(e.getEntity()) != null) {
                post(new PlayerEvent.ItemSmeltedEvent(player(e.getEntity()), Stacks1122.fromModern(e.getSmelting())));
            }
        });

        bus.addListener((net.minecraftforge.event.entity.EntityJoinLevelEvent e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.EntityJoinWorldEvent.class)) return;
            Side side = e.getLevel() instanceof net.minecraft.server.level.ServerLevel
                    ? Side.SERVER
                    : e.getLevel().isClientSide() ? Side.CLIENT : null;
            Side previousSide = legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLCommonHandler.mcc$enterEffectiveSide(side);
            try {
                var view = EntityBridge1122.wrap(e.getEntity());
                if (view != null && post(new legacyconnector.v1_12_2.net.minecraftforge.event.entity.EntityJoinWorldEvent(view, WorldBridge1122.wrap(e.getLevel())))) {
                    e.setCanceled(true);
                }
            } finally {
                legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLCommonHandler.mcc$restoreEffectiveSide(previousSide);
            }
        });
        // World.addEventListener: the listeners of a legacy world view hear of every entity of the level, not only of those added through its API
        bus.addListener((net.minecraftforge.event.entity.EntityJoinLevelEvent e) -> worldListenerEntity(e.getLevel(), e.getEntity(), true));
        bus.addListener((net.minecraftforge.event.entity.EntityLeaveLevelEvent e) -> worldListenerEntity(e.getLevel(), e.getEntity(), false));
        bus.addListener((net.minecraftforge.event.level.LevelEvent.Load e) -> {
            // a world type with its own generator: the mod's generator exists before the mods hear of the world (RTG's onWorldLoad reads it)
            if (e.getLevel() instanceof net.minecraft.server.level.ServerLevel sl) {
                try {
                    org.kylebeep.legacyconnector.v1_12_2.dimension.LegacyChunkGenerator1122.attach(sl);
                } catch (RuntimeException | LinkageError ex) {
                    org.slf4j.LoggerFactory.getLogger("LegacyConnector/WorldTypes").error("The generator of the world type could not be created", ex);
                }
            }
            if (e.getLevel() instanceof net.minecraft.world.level.Level level) {
                try {
                    WorldBridge1122.wrap(level).mcc$initCapabilities();
                } catch (RuntimeException | LinkageError ex) {
                    org.slf4j.LoggerFactory.getLogger("LegacyConnector/WorldCapabilities").error("The capabilities of {} could not be made", level.dimension().location(), ex);
                }
            }
            if (e.getLevel() instanceof net.minecraft.world.level.Level level && wants(legacyconnector.v1_12_2.net.minecraftforge.event.world.WorldEvent.Load.class)) {
                post(new legacyconnector.v1_12_2.net.minecraftforge.event.world.WorldEvent.Load(WorldBridge1122.wrap(level)));
            }
        });
        bus.addListener((net.minecraftforge.event.level.LevelEvent.Unload e) -> {
            if (e.getLevel() instanceof net.minecraft.world.level.Level level && wants(legacyconnector.v1_12_2.net.minecraftforge.event.world.WorldEvent.Unload.class)) {
                post(new legacyconnector.v1_12_2.net.minecraftforge.event.world.WorldEvent.Unload(WorldBridge1122.wrap(level)));
            }
        });
        bus.addListener((net.minecraftforge.event.level.LevelEvent.Save e) -> {
            if (e.getLevel() instanceof net.minecraft.world.level.Level level && wants(legacyconnector.v1_12_2.net.minecraftforge.event.world.WorldEvent.Save.class)) {
                post(new legacyconnector.v1_12_2.net.minecraftforge.event.world.WorldEvent.Save(WorldBridge1122.wrap(level)));
            }
        });
        bus.addListener((net.minecraftforge.event.AnvilUpdateEvent e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.AnvilUpdateEvent.class)) return;
            var legacy = new legacyconnector.v1_12_2.net.minecraftforge.event.AnvilUpdateEvent(Stacks1122.fromModern(e.getLeft()),
                    Stacks1122.fromModern(e.getRight()), e.getName(), (int) e.getCost());
            post(legacy);
            if (legacy.isCanceled()) {
                e.setCanceled(true);
            } else if (legacy.getOutput() != null && !legacy.getOutput().isEmpty()) {
                e.setOutput(Stacks1122.toModern(legacy.getOutput()));
                e.setCost(legacy.getCost());
                e.setMaterialCost(legacy.getMaterialCost());
            }
        });
        // GameRegistry.registerFuelHandler: as in 1.12's furnace, the handlers give the burn time of what is no fuel by the usual rules, for any item
        bus.addListener((net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent e) -> {
            if (e.getBurnTime() > 0 || e.getItemStack().isEmpty() || !legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry.mcc$hasFuelHandlers()) return;
            try {
                int t = legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry.getFuelValue(Stacks1122.fromModern(e.getItemStack()));
                if (t > 0) e.setBurnTime(t);
            } catch (RuntimeException | LinkageError ex) {
                // a handler that cannot answer for an item it never saw (a modern-only item): no fuel by it
            }
        });
        bus.addListener((net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent e) -> {
            if (e.getItemStack().isEmpty() || !wants(legacyconnector.v1_12_2.net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent.class)) return;
            var legacy = new legacyconnector.v1_12_2.net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent(Stacks1122.fromModern(e.getItemStack()),
                    e.getBurnTime());
            post(legacy);
            if (legacy.isCanceled()) e.setBurnTime(legacy.getBurnTime());
        });
        bus.addListener((net.minecraftforge.event.ServerChatEvent e) -> {
            EntityPlayer p;
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.ServerChatEvent.class) || !((p = player(e.getPlayer())) instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP mp)) return;
            String text = org.kylebeep.legacyconnector.v1_6_4.bridge.ChatListeners164.text(e);
            var line = org.kylebeep.legacyconnector.core.ChatLines.line(e);
            var component = line != null ? Texts1122.legacy(line)
                    : new legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation("chat.type.text", p.getDisplayName(),
                            legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks.newChatWithLinks(text));
            var given = component.mcc$modern();
            var legacy = new legacyconnector.v1_12_2.net.minecraftforge.event.ServerChatEvent(mp, text, component);
            post(legacy);
            if (legacy.isCanceled()) e.setCanceled(true);
            else org.kylebeep.legacyconnector.core.ChatLines.answer(e, given, legacy.getComponent() == null ? null : legacy.getComponent().mcc$modern());
        });
        org.kylebeep.legacyconnector.core.ChatLines.listen();
        bus.addListener((net.minecraftforge.event.entity.player.PlayerEvent.NameFormat e) -> {
            EntityPlayer p;
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerEvent.NameFormat.class) || (p = player(e.getEntity())) == null) return;
            String current = org.kylebeep.legacyconnector.core.LegacyText.of(e.getDisplayname());
            var legacy = new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerEvent.NameFormat(p, e.getUsername().getString());
            legacy.setDisplayname(current);
            post(legacy);
            if (legacy.getDisplayname() != null && !legacy.getDisplayname().equals(current)) e.setDisplayname(net.minecraft.network.chat.Component.literal(legacy.getDisplayname()));
        });
        DimensionHooks1122.register(bus);
        registerLiving(bus);
        ArmorBridge1122.register(bus);
        registerInteractions(bus);
        registerAreaF(bus);
        EntityEvents1122.register(bus);
        CustomItemEntities1122.register(bus);
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) Client.register(bus);
    }

    // ------------------------------------------------------------------ Forge living, player and block events

    /** Posts LivingUpdateEvent for a living entity; true when a handler cancelled the update. */
    static boolean livingUpdate(net.minecraft.world.entity.LivingEntity le) {
        if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent.class)) return false;
        var entity = living(le);
        if (entity == null) return false;
        // posted before the base update set prevPos: the event sees the previous tick's start position
        entity.mcc$beginEventTick();
        try {
            return post(new legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent(entity));
        } finally {
            entity.mcc$endEventTick();
        }
    }

    private static legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase living(net.minecraft.world.entity.Entity e) {
        return EntityBridge1122.wrap(e) instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase l ? l : null;
    }

    private static legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos(net.minecraft.core.BlockPos p) {
        return new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(p.getX(), p.getY(), p.getZ());
    }

    private static legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d vec(net.minecraft.world.phys.Vec3 v) {
        return v == null ? null : new legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d(v.x, v.y, v.z);
    }

    private static legacyconnector.v1_12_2.net.minecraft.util.EnumFacing face(net.minecraft.core.Direction d) {
        return d == null ? null : legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.mcc$of(d);
    }

    private static legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand(net.minecraft.world.InteractionHand h) {
        return h == net.minecraft.world.InteractionHand.OFF_HAND ? legacyconnector.v1_12_2.net.minecraft.util.EnumHand.OFF_HAND
                : legacyconnector.v1_12_2.net.minecraft.util.EnumHand.MAIN_HAND;
    }

    private static net.minecraftforge.eventbus.api.Event.Result tri(Event.Result r) {
        return r == Event.Result.ALLOW ? net.minecraftforge.eventbus.api.Event.Result.ALLOW : r == Event.Result.DENY ? net.minecraftforge.eventbus.api.Event.Result.DENY : net.minecraftforge.eventbus.api.Event.Result.DEFAULT;
    }

    private static net.minecraft.world.InteractionResult result(legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult r) {
        return r == legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS ? net.minecraft.world.InteractionResult.SUCCESS
                : r == legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.FAIL ? net.minecraft.world.InteractionResult.FAIL : net.minecraft.world.InteractionResult.PASS;
    }

    private static void registerLiving(IEventBus bus) {
        // 1.12.2 posted LivingAttackEvent and then LivingHurtEvent before armour, LivingDamageEvent after it
        // Forge 1.20.1 keeps 1.12's order: LivingAttackEvent before the hurt cooldown, LivingHurtEvent before armour, LivingDamageEvent after it
        bus.addListener((net.minecraftforge.event.entity.living.LivingAttackEvent e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingAttackEvent.class)) return;
            var entity = living(e.getEntity());
            if (entity != null && post(new legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingAttackEvent(entity,
                    legacyconnector.v1_12_2.net.minecraft.util.DamageSource.mcc$of(e.getSource()), e.getAmount()))) e.setCanceled(true);
        });
        bus.addListener((net.minecraftforge.event.entity.living.LivingHurtEvent e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingHurtEvent.class)) return;
            var entity = living(e.getEntity());
            if (entity == null) return;
            var event = new legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingHurtEvent(entity,
                    legacyconnector.v1_12_2.net.minecraft.util.DamageSource.mcc$of(e.getSource()), e.getAmount());
            if (post(event)) e.setCanceled(true);
            else e.setAmount(event.getAmount());
            // after the event, with the same source object: mods leave values on it there that their armour hooks read
            if (armour) {
                e.addReductionModifier(net.minecraftforge.common.damagesource.DamageContainer.Reduction.ARMOR, (container, reduction) ->
                        org.kylebeep.legacyconnector.v1_12_2.entity.LivingSteps1122.armour(entity, source, container.getNewDamage(), reduction));
            }
        });
        bus.addListener((net.minecraftforge.event.entity.living.LivingDamageEvent e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingDamageEvent.class)) return;
            var entity = living(e.getEntity());
            if (entity == null) return;
            var event = new legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingDamageEvent(entity,
                    legacyconnector.v1_12_2.net.minecraft.util.DamageSource.mcc$of(e.getSource()), e.getAmount());
            if (post(event)) e.setCanceled(true);
            else e.setAmount(event.getAmount());
        });
        // a mod's maxHurtResistantTime: the window a full hit starts (the modern hurt reads it only on that branch, as 1.12 set it)
        // (Forge 1.20.1 has no event for it: a full hit has just set the 20 ticks when LivingHurtEvent comes)
        bus.addListener((net.minecraftforge.event.entity.living.LivingHurtEvent e) -> {
            if (e.getEntity().invulnerableTime == 20)
                e.getEntity().invulnerableTime = legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase.mcc$hurtWindow(e.getEntity(), 20);
        });
        bus.addListener((net.minecraftforge.event.entity.living.LivingDeathEvent e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingDeathEvent.class)) return;
            var entity = living(e.getEntity());
            if (entity != null && post(new legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingDeathEvent(entity,
                    legacyconnector.v1_12_2.net.minecraft.util.DamageSource.mcc$of(e.getSource())))) {
                e.setCanceled(true);
            }
        });
        // 1.12.2: a dying player's drops go through PlayerDropsEvent (Tombstone, soulbound mods), everything else through LivingDropsEvent
        bus.addListener((net.minecraftforge.event.entity.living.LivingDropsEvent e) -> {
            boolean isPlayer = e.getEntity() instanceof net.minecraft.world.entity.player.Player;
            Class<? extends Event> type = isPlayer ? legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerDropsEvent.class
                    : legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingDropsEvent.class;
            if (!wants(type) && !(isPlayer && wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingDropsEvent.class))) return;
            var entity = living(e.getEntity());
            if (entity == null) return;
            java.util.ArrayList<legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem> drops = new java.util.ArrayList<>();
            for (var item : e.getDrops()) if (EntityBridge1122.wrap(item) instanceof legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem legacyItem) drops.add(legacyItem);
            var source = legacyconnector.v1_12_2.net.minecraft.util.DamageSource.mcc$of(e.getSource());
            legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingDropsEvent legacy = isPlayer && entity instanceof EntityPlayer p
                    ? new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerDropsEvent(p, source, drops, e.isRecentlyHit())
                    : new legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingDropsEvent(entity, source, drops, looting(entity, source), e.isRecentlyHit());
            if (post(legacy)) {
                e.setCanceled(true);
                return;
            }
            // listeners may have removed drops or added their own: the modern list becomes what the legacy list holds
            e.getDrops().clear();
            for (var item : drops) {
                if (item != null && item.mcc$entity instanceof net.minecraft.world.entity.item.ItemEntity modern) e.getDrops().add(modern);
            }
        });
        bus.addListener((net.minecraftforge.event.entity.living.LivingFallEvent e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingFallEvent.class)) return;
            var entity = living(e.getEntity());
            if (entity == null) return;
            var event = new legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingFallEvent(entity, e.getDistance(), e.getDamageMultiplier());
            if (post(event)) e.setCanceled(true);
            e.setDistance(event.getDistance());
            e.setDamageMultiplier(event.getDamageMultiplier());
        });
        bus.addListener((net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent.class)) return;
            var entity = living(e.getEntity());
            if (entity != null) post(new legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent(entity));
        });
        PlayerSwaps1122.register(bus); // a coremod's subclass of the player class: its overrides are forwarded from the modern player
        CoremodSites1122.register(bus); // hooks of 1.12.2 coremods in Minecraft's own classes, replayed generically
        // 1.12.2 posted LivingUpdateEvent first thing in EntityLivingBase.onUpdate. A player's update ran its own start before that
        // (noClip = isSpectator(), ...), so a handler's noClip or motion held for that tick's move: players get the event from
        // Player.tick's super.tick() call (PlayerLivingUpdateMixin), every other living entity before its tick.
        org.kylebeep.legacyconnector.core.PlayerLivingUpdate.add(EventBridge1122::livingUpdate);
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.EntityTickEvent.Pre e) -> {
            if (!(e.getEntity() instanceof net.minecraft.world.entity.LivingEntity le)
                    || e.getEntity() instanceof net.minecraft.world.entity.player.Player) return;
            if (livingUpdate(le)) e.setCanceled(true);
        });
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.EntityTickEvent.Post e) -> {
            if (!(e.getEntity() instanceof net.minecraft.world.entity.LivingEntity)
                    || !wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent.class)) return;
            // this tick's start position is the next LivingUpdateEvent's prevPos (only views that exist: no view is made here)
            if (EntityBridge1122.existing(e.getEntity()) instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase living && !living.mcc$hosted()) {
                living.mcc$endTick();
            }
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerEvent.Clone e) -> {
            if (!e.isWasDeath()) {
                EntityPlayer now = player(e.getEntity()), before = player(e.getOriginal());
                if (now != null && before != null && before.mcc$hasExtended()) now.mcc$takeOverExtended(before);
            }
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerEvent.Clone.class)) return;
            EntityPlayer player = player(e.getEntity()), original = player(e.getOriginal());
            if (player != null && original != null) post(new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerEvent.Clone(player, original, e.isWasDeath()));
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed.class)) return;
            EntityPlayer player = player(e.getEntity());
            if (player == null) return;
            var at = e.getPosition().map(EventBridge1122::pos).orElse(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.ORIGIN);
            var event = new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed(player, StatesBridge1122.toLegacy(e.getState()), e.getOriginalSpeed(), at);
            event.setNewSpeed(e.getNewSpeed()); // what other mods made of it so far
            if (post(event)) e.setCanceled(true);
            else e.setNewSpeed(event.getNewSpeed());
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerEvent.StartTracking e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerEvent.StartTracking.class)) return;
            EntityPlayer player = player(e.getEntity());
            if (player != null) post(new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerEvent.StartTracking(player, EntityBridge1122.wrap(e.getTarget())));
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerEvent.StopTracking e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerEvent.StopTracking.class)) return;
            EntityPlayer player = player(e.getEntity());
            if (player != null) post(new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerEvent.StopTracking(player, EntityBridge1122.wrap(e.getTarget())));
        });
    }

    private static void registerInteractions(IEventBus bus) {
        bus.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock.class)) return;
            EntityPlayer player = player(e.getEntity());
            if (player == null) return;
            var event = new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, hand(e.getHand()),
                    pos(e.getPos()), face(e.getFace()), vec(e.getHitVec().getLocation()));
            // handlers that trace the player's look on the server see the click's aim, as onBlockActivated does (ClickAim)
            AutoCloseable aim = org.kylebeep.legacyconnector.core.ClickAim.begin(e.getEntity(), e.getHitVec().getLocation());
            boolean canceled;
            try {
                canceled = post(event);
            } finally {
                org.kylebeep.legacyconnector.core.ClickAim.end(aim);
            }
            if (canceled) {
                e.setCanceled(true);
                e.setCancellationResult(FailedClick1122.answered(result(event.getCancellationResult()), e.getLevel().isClientSide()));
                return;
            }
            e.setUseBlock(tri(event.getUseBlock()));
            e.setUseItem(tri(event.getUseItem()));
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem.class)) return;
            EntityPlayer player = player(e.getEntity());
            if (player == null) return;
            var event = new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem(player, hand(e.getHand()));
            if (post(event)) {
                e.setCanceled(true);
                e.setCancellationResult(result(event.getCancellationResult()));
            } else if (event.mcc$useItem() == legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event.Result.DENY && e.getEntity() instanceof net.minecraft.server.level.ServerPlayer server) {
                // 1.8: a handler denied the item without cancelling; only the server looked at that, and told the client what it holds
                e.setCanceled(true);
                e.setCancellationResult(net.minecraft.world.InteractionResult.PASS);
                server.containerMenu.sendAllDataToRemote();
            }
        });
        // a click at nothing, on the client only as in 1.12 (weapons that act on a swing send their own packet from here)
        bus.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickEmpty e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickEmpty.class)) return;
            EntityPlayer player = player(e.getEntity());
            if (player != null) post(new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickEmpty(player, hand(e.getHand())));
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickEmpty e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickEmpty.class)) return;
            EntityPlayer player = player(e.getEntity());
            if (player != null) post(new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickEmpty(player));
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.class)) return;
            EntityPlayer player = player(e.getEntity());
            if (player == null) return;
            var p = e.getPos();
            var event = new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock(player, pos(p), face(e.getFace()),
                    new legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d(p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D));
            if (post(event)) {
                e.setCanceled(true);
                return;
            }
            e.setUseBlock(tri(event.getUseBlock()));
            e.setUseItem(tri(event.getUseItem()));
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract.class)) return;
            EntityPlayer player = player(e.getEntity());
            var target = EntityBridge1122.wrap(e.getTarget());
            if (player == null || target == null) return;
            var event = new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(player, hand(e.getHand()), target);
            if (post(event)) {
                e.setCanceled(true);
                e.setCancellationResult(result(event.getCancellationResult()));
            }
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract e) -> { // 1.8 mods
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.EntityInteractEvent.class)) return;
            EntityPlayer player = player(e.getEntity());
            var target = EntityBridge1122.wrap(e.getTarget());
            if (player == null || target == null) return;
            if (org.kylebeep.legacyconnector.core.EntityClickOnce.canceled(e.getEntity(), e.getTarget(), e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND,
                    () -> post(new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.EntityInteractEvent(player, target)))) e.setCanceled(true);
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific.class)) return;
            EntityPlayer player = player(e.getEntity());
            var target = EntityBridge1122.wrap(e.getTarget());
            if (player == null || target == null) return;
            var event = new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific(player, hand(e.getHand()), target, vec(e.getLocalPos()));
            if (post(event)) {
                e.setCanceled(true);
                e.setCancellationResult(result(event.getCancellationResult()));
            }
        });
        // shears on IShearable blocks (leaves, bushes): 1.12's ItemShears.onBlockStartBreak
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.LOW, Shears1122::onBreak);
        // Forge's Item.onBlockStartBreak of a legacy item (NeoForge has no such hook): after the break event, true cancels the break. Area
        // tools break their other blocks here; the blocks they break themselves are no new start.
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, (net.minecraftforge.event.level.BlockEvent.BreakEvent e) -> {
            if (e.isCanceled() || START_BREAK.get() || !(e.getPlayer() instanceof net.minecraft.server.level.ServerPlayer sp)) return;
            var stack = sp.getMainHandItem();
            if (!(stack.getItem() instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Item item)) return;
            START_BREAK.set(true);
            try {
                if (item.mcc$blockStartBreak(stack, e.getPos(), sp)) e.setCanceled(true);
            } finally {
                START_BREAK.set(false);
            }
        });
        bus.addListener((net.minecraftforge.event.level.BlockEvent.BreakEvent e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.world.BlockEvent.BreakEvent.class)) return;
            if (!(e.getLevel() instanceof net.minecraft.world.level.Level level)) return;
            var legacyState = StatesBridge1122.toLegacy(e.getState());
            if (legacyState == null) return; // a block 1.12 never had
            var event = new legacyconnector.v1_12_2.net.minecraftforge.event.world.BlockEvent.BreakEvent(WorldBridge1122.wrap(level), pos(e.getPos()),
                    legacyState, player(e.getPlayer()));
            if (post(event)) e.setCanceled(true);
        });
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.BlockDropsEvent e) -> {
            if (!wants(legacyconnector.v1_12_2.net.minecraftforge.event.world.BlockEvent.HarvestDropsEvent.class)) return;
            harvestDrops(e);
        });
    }

    /**
     * HarvestDropsEvent over the modern drops: the legacy list holds the dropped stacks; if handlers change it (or lower the drop
     * chance) the item entities are rebuilt from it at the block.
     */
    private static void harvestDrops(org.kylebeep.legacyconnector.forge.compat.event.BlockDropsEvent e) {
        var level = e.getLevel();
        java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> drops = new java.util.ArrayList<>();
        // iron and gold ore dropped themselves in this version: shown so, and the raw metal again if no handler touches it
        for (var entity : e.getDrops()) {
            var old = org.kylebeep.legacyconnector.core.OldOreDrops.asBefore(e.getState(), entity.getItem());
            var shown = Stacks1122.fromModern(old != null ? old : entity.getItem());
            if (old != null) shown.mcc$shownAsOre = true;
            drops.add(shown);
        }
        java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> before = new java.util.ArrayList<>();
        for (var d : drops) before.add(d.copy());
        var breaker = e.getBreaker() instanceof net.minecraft.world.entity.player.Player p ? player(p) : null;
        int fortune = 0;
        boolean silk = false;
        if (!e.getTool().isEmpty()) {
            fortune = e.getTool().getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.BLOCK_FORTUNE);
            silk = e.getTool().getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH) > 0;
        }
        var legacyState = StatesBridge1122.toLegacy(e.getState());
        if (legacyState == null) return; // a block 1.12 never had: no legacy handler knows it (and none expects a null state)
        var event = new legacyconnector.v1_12_2.net.minecraftforge.event.world.BlockEvent.HarvestDropsEvent(WorldBridge1122.wrap(level), pos(e.getPos()),
                legacyState, fortune, 1.0F, drops, breaker, silk);
        post(event);
        boolean changed = event.getDropChance() < 1.0F || drops.size() != before.size();
        for (int i = 0; !changed && i < drops.size(); i++) {
            changed = !legacyconnector.v1_12_2.net.minecraft.item.ItemStack.areItemStacksEqual(drops.get(i), before.get(i));
        }
        if (!changed) return;
        e.getDrops().clear();
        var at = e.getPos();
        for (var stack : drops) {
            if (stack == null || stack.isEmpty() || level.random.nextFloat() > event.getDropChance()) continue;
            var modern = Stacks1122.dropped(stack);
            var item = new net.minecraft.world.entity.item.ItemEntity(level, at.getX() + 0.5D, at.getY() + 0.5D, at.getZ() + 0.5D, modern);
            item.setDefaultPickUpDelay();
            e.getDrops().add(item);
        }
    }

    private static int dimension(net.minecraft.server.MinecraftServer server, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> key) {
        var level = server == null ? null : server.getLevel(key);
        return level == null ? 0 : WorldBridge1122.dimensionId(level);
    }

    private static final java.util.concurrent.atomic.AtomicBoolean WARNED_PROVIDER_TICK = new java.util.concurrent.atomic.AtomicBoolean();

    /** 1.12.2 posted WorldTickEvent for server worlds (the client had ClientTickEvent). */
    private static void worldTick(net.minecraft.world.level.Level level, TickEvent.Phase phase) {
        if (!level.isClientSide() && phase == TickEvent.Phase.END && level instanceof net.minecraft.server.level.ServerLevel) {
            // 1.12 (Forge) ran WorldProvider.onWorldUpdateEntities every world tick: the End's provider ticks its dragon fight there (a mod's own End)
            try {
                var world = WorldBridge1122.wrap(level);
                var provider = legacyconnector.v1_12_2.net.minecraft.world.World.mcc$get$provider(world);
                if (provider != null) provider.onWorldUpdateEntities();
            } catch (RuntimeException e) {
                if (WARNED_PROVIDER_TICK.compareAndSet(false, true)) LOG.warn("A world provider's onWorldUpdateEntities failed: {}", e.toString());
            }
        }
        // both sides: 1.12.2's World.updateWeather asked the provider on the client too
        if (phase == TickEvent.Phase.START) org.kylebeep.legacyconnector.v1_12_2.dimension.DimensionTime1122.weather(level);
        if (level.isClientSide() || !wants(TickEvent.WorldTickEvent.class)) return;
        MinecraftForge.EVENT_BUS.mcc$postTick(new TickEvent.WorldTickEvent(Side.SERVER, phase, WorldBridge1122.wrap(level)));
    }

    private static void playerTick(net.minecraft.world.entity.player.Player p, TickEvent.Phase phase) {
        if (!wants(TickEvent.PlayerTickEvent.class)) return;
        EntityPlayer player = player(p);
        if (player == null) return;
        // START came before EntityPlayer.onUpdate, so prevPos was still the previous tick's start; the server had just placed its player (prevPos = pos)
        boolean before = phase == TickEvent.Phase.START && p.level().isClientSide();
        if (before) player.mcc$beginEventTick();
        try {
            post(new TickEvent.PlayerTickEvent(phase, player));
        } finally {
            if (before) player.mcc$endEventTick();
            else if (p.level().isClientSide()) player.mcc$endTick();
        }
    }

    /**
     * The END of the render tick, posted while the frame's screen or HUD is drawn; the caller has begun a GUI render context. 1.12 posted it after the
     * whole frame in the overlay's coordinates, and mods draw their HUDs from it (Galacticraft's launch countdown, rocket and lander displays, #336),
     * which draws nothing once the GUI pass is over.
     */
    public static void renderTickEnd(float partial) {
        frameEndPosted = true;
        if (wants(TickEvent.RenderTickEvent.class) && !org.kylebeep.legacyconnector.core.client.LegacyRenderTicks.transitionFrame()) post(new TickEvent.RenderTickEvent(TickEvent.Phase.END, partial));
    }

    /** The current frame's END has been posted from the GUI pass. */
    private static boolean frameEndPosted;

    /**
     * Tells the mods which channels the other end has. The layer's one payload carries them all: an end that takes it runs the layer, and its legacy
     * mods are taken to be the same as here (their names are not exchanged). An end without the layer has none, and nothing is posted.
     */
    private static <S extends legacyconnector.v1_12_2.net.minecraft.network.INetHandler> void channelsKnown(net.minecraft.network.Connection connection, Side side, Class<S> type) {
        if (connection == null || !wants(FMLNetworkEvent.CustomPacketRegistrationEvent.class)) return;
        if (!net.minecraftforge.network.registration.NetworkRegistry.hasChannel(connection, net.minecraft.network.ConnectionProtocol.PLAY,
                org.kylebeep.legacyconnector.core.network.LegacyPayload.TYPE.id())) return;
        var names = legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE.mcc$channelNames();
        if (names.isEmpty()) return;
        var manager = legacyconnector.v1_12_2.net.minecraft.network.NetworkManager.mcc$of(connection);
        if (type.isInstance(manager.getNetHandler())) post(new FMLNetworkEvent.CustomPacketRegistrationEvent<>(manager, names, "REGISTER", side, type));
    }

    private static final class Client {
        /** The connection ClientConnectedToServerEvent was posted for: once per connection, before its first world or login, whichever comes first. */
        private static volatile Object connectedPostedFor;

        private static void connected(net.minecraft.network.Connection connection) {
            if (connection == null || connectedPostedFor == connection) return;
            connectedPostedFor = connection;
            channelsKnown(connection, Side.CLIENT, legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient.class);
            if (wants(FMLNetworkEvent.ClientConnectedToServerEvent.class))
                post(new FMLNetworkEvent.ClientConnectedToServerEvent(legacyconnector.v1_12_2.net.minecraft.network.NetworkManager.mcc$of(connection), "MODDED"));
        }

        static void register(IEventBus bus) {
            // 1.12 posted it when the connection opened: mods reset their per-session client state there (without it Sync's camera zoom state
            // stayed at its zero defaults and hid the HUD, #393)
            bus.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, (net.minecraftforge.event.level.LevelEvent.Load e) -> {
                if (!e.getLevel().isClientSide()) return;
                var listener = net.minecraft.client.Minecraft.getInstance().getConnection();
                if (listener != null) connected(listener.getConnection());
            });
            bus.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn e) -> connected(e.getConnection()));
            bus.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> {
                if (e.getConnection() == null) return;
                connectedPostedFor = null;
                if (wants(FMLNetworkEvent.ClientDisconnectionFromServerEvent.class))
                    post(new FMLNetworkEvent.ClientDisconnectionFromServerEvent(legacyconnector.v1_12_2.net.minecraft.network.NetworkManager.mcc$of(e.getConnection())));
            });
            bus.addListener((net.minecraftforge.event.entity.player.ItemTooltipEvent e) -> itemTooltip(e));
            bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.ClientTickEvent.Pre e) -> {
                if (wants(TickEvent.ClientTickEvent.class)) post(new TickEvent.ClientTickEvent(TickEvent.Phase.START));
            });
            bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.ClientTickEvent.Post e) -> {
                if (wants(TickEvent.ClientTickEvent.class)) post(new TickEvent.ClientTickEvent(TickEvent.Phase.END));
            });
            bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.RenderFrameEvent.Pre e) -> {
                frameEndPosted = false;
                // not in the frames a world change draws (see LegacyRenderTicks): 1.12 posted no render tick while it loaded a world
                if (wants(TickEvent.RenderTickEvent.class) && !org.kylebeep.legacyconnector.core.client.LegacyRenderTicks.transitionFrame()) post(new TickEvent.RenderTickEvent(TickEvent.Phase.START, e.getPartialTick()));
            });
            bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.RenderFrameEvent.Post e) -> {
                // normally posted from the GUI pass (renderTickEnd); a frame that drew neither a screen nor the HUD (F1) still ends here
                if (!frameEndPosted && wants(TickEvent.RenderTickEvent.class) && net.minecraft.client.Minecraft.getInstance().screen == null && !org.kylebeep.legacyconnector.core.client.LegacyRenderTicks.transitionFrame()) post(new TickEvent.RenderTickEvent(TickEvent.Phase.END, e.getPartialTick()));
            });
        }
    }

    /** In a class of its own: verifying the bridge must not load the local player class on a dedicated server. */
    private static final class LocalViewer {
        static net.minecraft.world.entity.player.Player get() {
            return net.minecraft.client.Minecraft.getInstance().player;
        }
    }

    /**
     * {@link ItemBridge1122#properties} gives a damageable 1.12 item max damage + 1 (1.12 broke at damage > max, the modern game at damage >= max), so the
     * advanced tooltip's "Durability: x / y" read one higher than in the original (IC2 Classic jetpack, inactive fuel cell: #233). Show the 1.12 numbers.
     */
    private static void legacyDurabilityLine(net.minecraftforge.event.entity.player.ItemTooltipEvent e) {
        var stack = e.getItemStack();
        if (stack.isEmpty() || !stack.isDamageableItem()) return;
        var item = stack.getItem();
        if (!(item instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Item
                || item instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockItem
                || item instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.TwinOreItem1122)) return;
        var lines = e.getToolTip();
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && "item.durability".equals(t.getKey())) {
                int max = stack.getMaxDamage() - 1;
                lines.set(i, net.minecraft.network.chat.Component.translatable("item.durability", max - stack.getDamageValue(), max)
                        .withStyle(lines.get(i).getStyle()));
            }
        }
    }

    /** 1.12.2 tooltip handlers edit a list of formatted strings: unchanged lines keep their modern component. */
    private static void itemTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent e) {
        legacyDurabilityLine(e);
        var type = legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.ItemTooltipEvent.class;
        if (!wants(type) || e.getItemStack().isEmpty()) return;
        // the creative search index builds tooltips with no player; handlers read the player's world unguarded
        var modern = e.getEntity() != null ? e.getEntity() : LocalViewer.get();
        if (modern == null) return;
        EntityPlayer player = player(modern);
        if (player == null) return;
        java.util.List<net.minecraft.network.chat.Component> original = new java.util.ArrayList<>(e.getToolTip());
        java.util.List<String> lines = new java.util.ArrayList<>();
        for (var c : original) lines.add(c.getString());
        var before = java.util.List.copyOf(lines);
        post(new legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.ItemTooltipEvent(Stacks1122.fromModern(e.getItemStack()), player, lines,
                e.getFlags().isAdvanced()));
        if (lines.equals(before)) return;
        e.getToolTip().clear();
        e.getToolTip().addAll(org.kylebeep.legacyconnector.core.TooltipLines.merge(original, before, lines, Stacks1122::legacyText));
    }

    // ------------------------------------------------------------------ area F: FML item pickup

    private static void registerAreaF(IEventBus bus) {
        // a generator-spawned entity's saved copy joins with its chunk: the pending entry goes (listed once), and a removed one stays gone
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, (net.minecraftforge.event.entity.EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide() && legacyconnector.v1_12_2.net.minecraft.world.World.mcc$joined(e.getEntity().getUUID())) e.setCanceled(true);
        });
        // a player throws an item out: posted before the item entity is spawned, as Forge 1.12 did (mods look for items next to it, e.g. to revive a tamed mob)
        bus.addListener((net.minecraftforge.event.entity.item.ItemTossEvent e) -> {
            boolean listeners = wants(legacyconnector.v1_12_2.net.minecraftforge.event.entity.item.ItemTossEvent.class);
            if (listeners && LOG.isInfoEnabled()) LOG.info("ItemTossEvent for {}: legacy player={}", e.getEntity().getItem(), player(e.getPlayer()) != null);
            if (!listeners || player(e.getPlayer()) == null) return;
            if (!(EntityBridge1122.wrap(e.getEntity()) instanceof legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem item)) return;
            var legacy = new legacyconnector.v1_12_2.net.minecraftforge.event.entity.item.ItemTossEvent(item, player(e.getPlayer()));
            boolean canceled = post(legacy);
            if (LOG.isInfoEnabled()) LOG.info("ItemTossEvent: canceled by a legacy handler={}", canceled);
            if (canceled) e.setCanceled(true);
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerEvent.ItemPickupEvent e) ->
                Pickups1122.tell(e.getEntity(), e.getOriginalEntity(), e.getStack(), EventBridge1122::post));
    }

    /** The looting level of the kill: a legacy mob asked for it when it dropped its loot (the event is posted once a kill), others are asked for here. */
    private static int looting(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase dying, legacyconnector.v1_12_2.net.minecraft.util.DamageSource source) {
        int asked = dying.mcc$looting;
        dying.mcc$looting = -1;
        return asked >= 0 ? asked : legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks.getLootingLevel(dying, source.getTrueSource(), source);
    }

    private static boolean listenerFailureLogged;

    /** Tells the world view's listeners ({@code World.addEventListener}) that an entity joined or left; nothing happens without a view and listeners. */
    private static void worldListenerEntity(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity entity, boolean added) {
        legacyconnector.v1_12_2.net.minecraft.world.World world = WorldBridge1122.peek(level);
        if (world == null || world.mcc$listeners().isEmpty()) return;
        try {
            var view = EntityBridge1122.wrap(entity);
            if (view == null) return;
            if (added) world.onEntityAdded(view);
            else world.onEntityRemoved(view);
        } catch (RuntimeException | LinkageError ex) {
            if (!listenerFailureLogged) {
                listenerFailureLogged = true;
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.12.2").warn("A world event listener failed on an entity event", ex);
            }
        }
    }
}
