package org.kylepitcock.legacyconnector.compat.kubejs;

import java.util.List;
import java.util.Locale;

/** The client side of {@code game.setLocalization}: entries of KubeJS's generated language files (client classes, so its own class). */
final class ZenLangClient {
    private ZenLangClient() {}

    static void add(dev.latvian.mods.kubejs.client.LangKubeEvent event, List<ZenChanges.Lang> entries) {
        var options = net.minecraft.client.Minecraft.getInstance().options;
        String inUse = options == null ? "en_us" : options.languageCode.toLowerCase(Locale.ROOT);
        for (ZenChanges.Lang e : entries) {
            if (e.key().isEmpty() || e.value().isEmpty()) continue;
            var lang = new dev.latvian.mods.kubejs.client.LangKubeEvent(e.lang() == null ? inUse : e.lang(), event.map());
            lang.add(LegacyZenPlugin.NS, e.key(), e.value());
            // a 1.12/1.7 vanilla key the modern game renamed (item.apple.name): the modern key is what the game shows
            String modern = org.kylepitcock.legacyconnector.core.VanillaLangKeys.modern(e.key());
            if (modern != null) lang.add(LegacyZenPlugin.NS, modern, e.value());
        }
    }
}
