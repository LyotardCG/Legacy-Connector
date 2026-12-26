package org.kylebeep.legacyconnector.v1_6_4.bridge;

import java.util.Arrays;
import legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityAnimal;
import legacyconnector.v1_7_10.net.minecraft.item.EnumRarity;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import org.kylebeep.legacyconnector.core.LegacyEnums;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Makes the constants a jar mod wrote into its own copy of a Minecraft enum (the loader's {@code EditedEnums} generates the calls). The arguments are those of the copy's
 * constructor, so they have the shape of the mod's Minecraft version.
 */
public final class EditedEnums {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/EnumHelper");

    private EditedEnums() {}

    /** The new constant, or null when the layer's enum has no constructor for the arguments (the mod then sees what it saw without it). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized Object add(Class<?> type, String name, Object[] arguments) {
        try {
            Object[] fitted = fit(type, arguments);
            if (fitted == null) {
                LOG.warn("No constructor of {} takes {} for the constant {} a mod wrote into it", type.getName(), Arrays.toString(arguments), name);
                return null;
            }
            // two mods may each have a RED of their own: the later one's constant gets another name, never the other mod's values
            String free = name;
            for (int n = 2; has(type, free); n++) free = name + "_" + n;
            return LegacyEnums.add((Class) type, free, fitted);
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("Could not add the constant {} a mod wrote into {}: {}", name, type.getName(), e.toString());
            return null;
        }
    }

    private static boolean has(Class<?> type, String name) {
        Object[] constants = type.getEnumConstants();
        if (constants != null) for (Object c : constants) if (((Enum<?>) c).name().equals(name)) return true;
        return false;
    }

    /** The arguments in a shape one of the enum's constructors takes, or null. */
    static Object[] fit(Class<?> type, Object[] arguments) {
        Object[] a = converted(type, arguments);
        if (LegacyEnums.accepts(type, a)) return a;
        // sources decompiled with MCP name the constant and its number a second time: CLOTH("CLOTH", 0, 5, ...)
        if (arguments.length >= 2 && arguments[0] instanceof String && arguments[1] instanceof Integer) {
            a = converted(type, Arrays.copyOfRange(arguments, 2, arguments.length));
            if (LegacyEnums.accepts(type, a)) return a;
        }
        return null;
    }

    private static Object[] converted(Class<?> type, Object[] a) {
        // the name colour was the number of the colour code up to 1.6.4
        if (type == EnumRarity.class && a.length == 2 && a[0] instanceof Integer colour && colour >= 0 && colour < 16) {
            return new Object[] {EnumChatFormatting.values()[colour], a[1]};
        }
        // (creature class, cap, material, peaceful): 1.7 added whether they are animals
        if (type == EnumCreatureType.class && a.length == 4 && a[0] instanceof Class<?> creature) {
            return new Object[] {creature, a[1], a[2], a[3], EntityAnimal.class.isAssignableFrom(creature)};
        }
        return a;
    }
}
