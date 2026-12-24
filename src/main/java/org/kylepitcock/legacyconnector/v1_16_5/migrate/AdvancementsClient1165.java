package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.Minecraft;

/** The client half of {@link Advancements1165}: the node of the client's advancement tree that holds an advancement. */
public final class AdvancementsClient1165 {
    private AdvancementsClient1165() {}

    static AdvancementNode node(AdvancementHolder holder) {
        // no game yet (a client still starting, or no client at all where the dist says client): no client tree
        Minecraft mc = Minecraft.getInstance();
        var connection = mc == null ? null : mc.getConnection();
        return connection == null ? null : Advancements1165.of(connection.getAdvancements().getTree(), holder);
    }
}
