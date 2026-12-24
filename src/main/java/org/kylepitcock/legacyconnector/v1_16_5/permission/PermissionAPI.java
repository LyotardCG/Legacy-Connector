package org.kylepitcock.legacyconnector.v1_16_5.permission;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.kylepitcock.legacyconnector.core.permission.NativePermissions;
import org.kylepitcock.legacyconnector.v1_16_5.permission.context.IContext;
import org.kylepitcock.legacyconnector.v1_16_5.permission.context.PlayerContext;

/**
 * Forge 36's permission nodes (1.18 replaced the API with typed {@code PermissionNode}s): mods register a node with a default level and ask whether a
 * player has it. A node of the default handler is also declared as a NeoForge permission node, so a permission mod can grant or deny it (as the 1.12.2
 * shim does); a mod that sets its own handler decides alone.
 */
public final class PermissionAPI {
    private static IPermissionHandler permissionHandler = DefaultPermissionHandler.INSTANCE;

    private PermissionAPI() {}

    public static void setPermissionHandler(IPermissionHandler handler) {
        if (handler == null) throw new NullPointerException("Permission handler can't be null!");
        permissionHandler = handler;
    }

    public static IPermissionHandler getPermissionHandler() {
        return permissionHandler;
    }

    public static String registerNode(String node, DefaultPermissionLevel level, String desc) {
        if (node == null || node.isEmpty()) throw new IllegalArgumentException("Permission node can't be empty");
        permissionHandler.registerNode(node, level, desc);
        if (permissionHandler == DefaultPermissionHandler.INSTANCE) {
            NativePermissions.declare(NativePermissions.legacyNodeName(node), desc,
                    player -> DefaultPermissionHandler.INSTANCE.hasPermission(player.getGameProfile(), node, null));
        }
        return node;
    }

    public static boolean hasPermission(GameProfile profile, String node, IContext context) {
        if (profile == null || node == null || node.isEmpty()) return false;
        if (permissionHandler == DefaultPermissionHandler.INSTANCE) {
            var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
            ServerPlayer online = server == null ? null : server.getPlayerList().getPlayer(profile.getId());
            Boolean decided = NativePermissions.query(online, NativePermissions.legacyNodeName(node));
            if (decided != null) return decided;
        }
        return permissionHandler.hasPermission(profile, node, context);
    }

    public static boolean hasPermission(Player player, String node) {
        return player != null && node != null && hasPermission(player.getGameProfile(), node, new PlayerContext(player));
    }
}
