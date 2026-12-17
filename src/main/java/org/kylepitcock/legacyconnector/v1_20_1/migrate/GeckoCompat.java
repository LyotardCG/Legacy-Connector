package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import legacyconnector.v1_20_1.net.minecraftforge.network.PacketDistributor.PacketTarget;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;

/**
 * GeckoLib 4.8 (1.20.1) code against GeckoLib 4.9 (1.21.1), rows of {@code forward/1.20.1/lib-*.tsv}: the render methods take the colour as one packed
 * ARGB int where 4.8 had four floats.
 */
public final class GeckoCompat {
    private GeckoCompat() {
    }

    /** {@code MolangParser.getVariable(name)} of 4.8: GeckoLib 4.9 keeps the variables in {@code MathParser} (reflection: no compile dependency on GeckoLib). */
    public static Object molangVariable(Object parser, String name) {
        try {
            return Class.forName("software.bernie.geckolib.loading.math.MathParser").getMethod("getVariableFor", String.class).invoke(null, name);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw e.getCause() instanceof RuntimeException r ? r : new IllegalStateException(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("GeckoLib without MathParser.getVariableFor", e);
        }
    }

    /** {@code (r, g, b, a)} floats of 0 to 1 as an ARGB int. */
    public static int pack(float r, float g, float b, float a) {
        return (to8(a) << 24) | (to8(r) << 16) | (to8(g) << 8) | to8(b);
    }

    private static int to8(float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255.0F)));
    }

    public static float red(int argb) {
        return ((argb >> 16) & 255) / 255.0F;
    }

    public static float green(int argb) {
        return ((argb >> 8) & 255) / 255.0F;
    }

    public static float blue(int argb) {
        return (argb & 255) / 255.0F;
    }

    public static float alpha(int argb) {
        return ((argb >>> 24) & 255) / 255.0F;
    }

    /** {@code super.applyMolangQueries(animatable, time)}: 4.8 set the stock queries there, 4.9 answers them from the actor being rendered. */
    public static void baseQueries(Object model, Object animatable, double time) {
    }

    /** {@code getPackedOverlay(animatable, u)} of 4.8's renderers: red while a living entity is hurt or dying, nothing otherwise. */
    public static int packedOverlay(Object renderer, Object animatable, float u) {
        if (!(animatable instanceof net.minecraft.world.entity.LivingEntity entity)) return net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        return net.minecraft.client.renderer.texture.OverlayTexture.pack(net.minecraft.client.renderer.texture.OverlayTexture.u(u),
                net.minecraft.client.renderer.texture.OverlayTexture.v(entity.hurtTime > 0 || entity.deathTime > 0));
    }

    /** {@code RenderUtils.getGeoModelForItem(item)} takes a stack now. */
    public static net.minecraft.world.item.ItemStack stackOf(net.minecraft.world.item.Item item) {
        return new net.minecraft.world.item.ItemStack(item);
    }

    // ---- a mod's own data tickets

    /** {@code streamCodec()} of a mod's 4.8 ticket. */
    public static StreamCodec<RegistryFriendlyByteBuf, Object> ticketCodec(Object ticket) {
        GeckoTicket legacy = (GeckoTicket) ticket;
        return StreamCodec.of((buffer, data) -> legacy.encode(data, buffer), legacy::decode);
    }

    public static void encodeTicket(Object ticket, Object data, FriendlyByteBuf buffer) {
        if (ticket instanceof GeckoTicket legacy) legacy.encode(data, buffer);
        else codec(ticket).encode(Round3Compat.registryBuffer(buffer), data);
    }

    public static Object decodeTicket(Object ticket, FriendlyByteBuf buffer) {
        return ticket instanceof GeckoTicket legacy ? legacy.decode(buffer) : codec(ticket).decode(Round3Compat.registryBuffer(buffer));
    }

    @SuppressWarnings("unchecked")
    private static StreamCodec<RegistryFriendlyByteBuf, Object> codec(Object ticket) {
        try {
            return (StreamCodec<RegistryFriendlyByteBuf, Object>) Class.forName("software.bernie.geckolib.constant.dataticket.SerializableDataTicket")
                    .getMethod("streamCodec").invoke(ticket);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("GeckoLib without SerializableDataTicket.streamCodec", e);
        }
    }

    // ---- packets to receivers the mod picks (Forge's PacketTarget); 4.9's packets are payloads of their own

    /** {@code GeckoLibNetwork.send(packet, target)}. */
    public static void send(Object packet, PacketTarget target) {
        target.send((CustomPacketPayload) packet);
    }

    public static void syncAnimData(Object animatable, long instanceId, Object ticket, Object data, PacketTarget target) {
        send(packet("SingletonDataSyncPacket", syncedId(animatable), instanceId, ticket, data), target);
    }

    public static void triggerAnim(Object animatable, long instanceId, String controller, String animation, PacketTarget target) {
        send(packet("SingletonAnimTriggerPacket", syncedId(animatable), instanceId, orEmpty(controller), animation), target);
    }

    public static void stopTriggeredAnim(Object animatable, Entity relatedEntity, long instanceId, String controller, String animation, PacketTarget target) {
        send(packet("StopTriggeredSingletonAnimPacket", syncedId(animatable), instanceId, orEmpty(controller), orEmpty(animation)), target);
    }

    /** 4.9 writes "any controller" as an empty name where 4.8 took null. */
    public static String orEmpty(String name) {
        return name == null ? "" : name;
    }

    private static String syncedId(Object animatable) {
        try {
            Class<?> geo = Class.forName("software.bernie.geckolib.animatable.GeoAnimatable");
            return (String) Class.forName("software.bernie.geckolib.util.GeckoLibUtil").getMethod("getSyncedSingletonAnimatableId", geo).invoke(null, animatable);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("GeckoLib without getSyncedSingletonAnimatableId", e);
        }
    }

    private static Object packet(String name, Object... args) {
        try {
            return Class.forName("software.bernie.geckolib.network.packet." + name).getConstructors()[0].newInstance(args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("GeckoLib packet " + name, e);
        }
    }

    /** {@code GeckoLib.initialize()}: 4.9 initialises itself as a mod. */
    public static void initialize() {
    }

    /**
     * {@code GeckoLibNetwork.registerSyncedAnimatable(GeoAnimatable)} (GeckoLib 4.0 to 4.2): 4.9 moved the registration of an animatable
     * whose animations the server triggers to {@code GeckoLibUtil}.
     */
    public static void registerSyncedAnimatable(Object animatable) {
        try {
            Class<?> geo = Class.forName("software.bernie.geckolib.animatable.GeoAnimatable", false, animatable.getClass().getClassLoader());
            java.lang.reflect.Method register;
            try {
                register = Class.forName("software.bernie.geckolib.util.GeckoLibUtil", true, geo.getClassLoader()).getMethod("registerSyncedAnimatable", geo);
            } catch (ReflectiveOperationException e) {
                // other 4.x builds keep it on SingletonGeoAnimatable
                register = Class.forName("software.bernie.geckolib.animatable.SingletonGeoAnimatable", true, geo.getClassLoader())
                        .getMethod("registerSyncedAnimatable", geo);
            }
            register.invoke(null, animatable);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            throw new IllegalStateException(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("GeckoLib 4.9 has no GeckoLibUtil.registerSyncedAnimatable", e);
        }
    }
}
