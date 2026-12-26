package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MigrateContext;

/** Texts of the modern game as 1.12.2's. */
public final class Texts1122 {
    private Texts1122() {}

    /** Through the JSON form both share; the bare words when that fails. */
    public static ITextComponent legacy(Component text) {
        if (text == null) return null;
        try {
            return ITextComponent.Serializer.jsonToComponent(Component.Serializer.toJson(text, MigrateContext.registries()));
        } catch (RuntimeException e) {
            return new TextComponentString(text.getString());
        }
    }
}
