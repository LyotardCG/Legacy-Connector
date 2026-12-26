package org.kylebeep.legacyconnector.v1_7_10.entity;

import java.lang.invoke.MethodHandle;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.boss.EntityDragonPart;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;

/**
 * Multi-part mobs of 1.7.10 mods: a body segment or hit box is an entity of its own (a hosted legacy entity, not a modern
 * {@code PartEntity}) that points at the mob it belongs to. Tooltips and name plates of overlay mods (Jade) should show the mob,
 * like they do for a modern part; this resolves such a part to its parent. The parent is found through the vanilla part class
 * ({@code EntityDragonPart.entityDragonObj}) or a public no-argument getter of the part named like "the base/parent/host".
 */
public final class EntityParts1710 {
    private static final Pattern PARENT_GETTER = Pattern.compile("get(Base|Parent|Host|Master|Main|Body|Boss|Root|Head|Owner)(Entity|Mob|Creature|Object)?");
    private static final Map<Class<?>, java.util.Optional<MethodHandle>> GETTERS = new ConcurrentHashMap<>();

    private EntityParts1710() {
    }

    /** The mob a legacy part entity belongs to, or null when {@code modern} is not a part. */
    public static net.minecraft.world.entity.Entity parentOf(net.minecraft.world.entity.Entity modern) {
        if (modern == null || modern instanceof net.minecraft.world.entity.LivingEntity || modern instanceof net.minecraft.world.entity.player.Player) return null;
        try {
            Entity legacy = EntityBridge.wrap(modern);
            if (legacy == null || legacy instanceof EntityLivingBase) return null;
            Object parent = null;
            if (legacy instanceof EntityDragonPart part) {
                parent = part.entityDragonObj;
            } else {
                MethodHandle m = GETTERS.computeIfAbsent(legacy.getClass(), EntityParts1710::findGetter).orElse(null);
                if (m != null) parent = org.kylebeep.legacyconnector.util.OwnMethods.invoke(m, legacy);
            }
            if (parent instanceof Entity e && e != legacy && e.mcc$entity != null && e.mcc$entity != modern) return e.mcc$entity;
        } catch (RuntimeException | LinkageError e) {
            // not a part, or the getter needs state the part lacks: show the entity itself
        }
        return null;
    }

    private static java.util.Optional<MethodHandle> findGetter(Class<?> type) {
        for (Class<?> c = type; c != null && c != Entity.class && c != Object.class; c = c.getSuperclass()) {
            for (org.kylebeep.legacyconnector.util.OwnMethods.Sig s : org.kylebeep.legacyconnector.util.OwnMethods.of(c)) {
                if (s.isStatic() || s.count() != 0 || !PARENT_GETTER.matcher(s.name()).matches()) continue;
                MethodHandle m = org.kylebeep.legacyconnector.util.OwnMethods.handle(c, s);
                if (m != null && Entity.class.isAssignableFrom(m.type().returnType())) return java.util.Optional.of(m);
            }
        }
        return java.util.Optional.empty();
    }
}
