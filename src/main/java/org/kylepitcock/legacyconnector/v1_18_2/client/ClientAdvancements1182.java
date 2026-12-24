package org.kylepitcock.legacyconnector.v1_18_2.client;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** The client's advancement tree, for 1.18.2's {@code Advancement.getChildren()} on a client ({@code Members1182}). */
public final class ClientAdvancements1182 {
    private ClientAdvancements1182() {}

    public static AdvancementNode node(AdvancementHolder holder) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : connection.getAdvancements().getTree().get(holder);
    }
}
