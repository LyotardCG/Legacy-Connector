package org.kylebeep.legacyconnector.core;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

/**
 * An entity's hitbox width, hitbox height and eye height as attributes of every living entity: factors of its own size, 1 by default (what Pehkui's
 * hitbox and eye height scales are). The game's own {@code generic.scale} is one factor for the whole entity and also scales the drawn body; a legacy
 * mod sets width and height apart, and draws its bigger or smaller body itself.
 * <p>
 * The server's {@link LegacyEntitySizes} are written here as modifiers, so the game sends them to every client that sees the entity. The modifiers are
 * transient: a legacy size was never saved, the mod sets it again. Another mod or {@code /attribute} may change the factors too.
 */
public final class SizeAttributes {
    private static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, "legacyconnector");
    static final RegistryObject<Attribute> WIDTH = attribute("hitbox_width");
    static final RegistryObject<Attribute> HEIGHT = attribute("hitbox_height");
    static final RegistryObject<Attribute> EYE_HEIGHT = attribute("eye_height");
    /** A legacy size that a pose changes in proportion, and one that is the same in every pose ({@link LegacyEntitySizes}). */
    private static final java.util.UUID BY_POSE = java.util.UUID.nameUUIDFromBytes("legacyconnector:legacy_size".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    private static final java.util.UUID ABSOLUTE = java.util.UUID.nameUUIDFromBytes("legacyconnector:legacy_size_absolute".getBytes(java.nio.charset.StandardCharsets.UTF_8));

    /** An entity's size by its attributes; 0: that one is not changed. */
    record Size(float width, float height, float eyeHeight, boolean absolute) {}

    private SizeAttributes() {}

    private static RegistryObject<Attribute> attribute(String name) {
        return ATTRIBUTES.register(name, () -> new RangedAttribute("attribute.name.legacyconnector." + name, 1.0, 1.0E-4, 1024.0).setSyncable(true));
    }

    public static void register(IEventBus modBus) {
        ATTRIBUTES.register(modBus);
        modBus.addListener((EntityAttributeModificationEvent event) -> event.getTypes().forEach(type -> {
            event.add(type, WIDTH.get());
            event.add(type, HEIGHT.get());
            event.add(type, EYE_HEIGHT.get());
        }));
        LegacyEntitySizes.install();
        // Back from the End the server's new player has no modifiers (ServerPlayer.restoreFrom takes over the base values only), but the client's new one
        // keeps the old one's (ClientPacketListener.handleRespawn): it would stay a giant that the server no longer knows.
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            AttributeMap attributes = player.getAttributes();
            player.connection.send(new ClientboundUpdateAttributesPacket(player.getId(),
                    List.of(attributes.getInstance(WIDTH.get()), attributes.getInstance(HEIGHT.get()), attributes.getInstance(EYE_HEIGHT.get()))));
        });
    }

    /** The server sent these attributes of the entity. shortcut: a size changed by /attribute on the server shows there with the next change of pose. */
    public static void received(LivingEntity entity, List<ClientboundUpdateAttributesPacket.AttributeSnapshot> sent) {
        for (var s : sent) {
            if (s.getAttribute() != WIDTH.get() && s.getAttribute() != HEIGHT.get() && s.getAttribute() != EYE_HEIGHT.get()) continue;
            entity.refreshDimensions();
            return;
        }
    }

    /** The type's standing eye height ({@code EntityDimensions} of 1.20.1 holds none). */
    private static float baseEye(LivingEntity entity, EntityDimensions base) {
        return entity.getEyeHeightAccess(net.minecraft.world.entity.Pose.STANDING, base);
    }

    /** Writes the server's legacy size of an entity (0: that one is not changed). */
    static void write(LivingEntity entity, float width, float height, float eyeHeight, boolean absolute) {
        if (entity.level() == null || entity.level().isClientSide() || entity.getAttributes() == null) return;
        EntityDimensions base = entity.getType().getDimensions();
        write(entity.getAttributes(), WIDTH.get(), factor(width, base.width), absolute);
        write(entity.getAttributes(), HEIGHT.get(), factor(height, base.height), absolute);
        write(entity.getAttributes(), EYE_HEIGHT.get(), factor(eyeHeight, baseEye(entity, base)), absolute);
    }

    private static void write(AttributeMap attributes, Attribute attribute, double factor, boolean absolute) {
        if (!attributes.hasAttribute(attribute)) return;
        java.util.UUID id = absolute ? ABSOLUTE : BY_POSE, other = absolute ? BY_POSE : ABSOLUTE;
        if (attributes.hasModifier(attribute, other)) attributes.getInstance(attribute).removeModifier(other);
        if (factor == 1.0) {
            if (attributes.hasModifier(attribute, id)) attributes.getInstance(attribute).removeModifier(id);
            return;
        }
        // mods write the size every tick: only a new one is sent
        AttributeInstance instance = attributes.getInstance(attribute);
        AttributeModifier now = instance.getModifier(id);
        if (now == null || now.getAmount() != factor - 1.0) {
            if (now != null) instance.removeModifier(id);
            instance.addTransientModifier(new AttributeModifier(id, "legacy size", factor - 1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    /** The size the attributes give, or null when they change nothing. */
    static Size read(LivingEntity entity) {
        AttributeMap attributes = entity.getAttributes();
        if (attributes == null) return null; // asked by the entity's constructor
        double width = value(attributes, WIDTH.get()), height = value(attributes, HEIGHT.get()), eye = value(attributes, EYE_HEIGHT.get());
        if (width == 1.0 && height == 1.0 && eye == 1.0) return null;
        EntityDimensions base = entity.getType().getDimensions();
        boolean absolute = attributes.hasModifier(WIDTH.get(), ABSOLUTE) || attributes.hasModifier(HEIGHT.get(), ABSOLUTE) || attributes.hasModifier(EYE_HEIGHT.get(), ABSOLUTE);
        return new Size(size(width, base.width), size(height, base.height), size(eye, baseEye(entity, base)), absolute);
    }

    private static double value(AttributeMap attributes, Attribute attribute) {
        return attributes.hasAttribute(attribute) ? attributes.getValue(attribute) : 1.0;
    }

    /** The factor for a size (0: not changed); in double precision, so {@link #size} gives exactly the size a mod wrote. */
    static double factor(float size, float base) {
        return size > 0.0F && base > 0.0F ? (double) size / base : 1.0;
    }

    static float size(double factor, float base) {
        return factor == 1.0 ? 0.0F : (float) (factor * base);
    }
}
