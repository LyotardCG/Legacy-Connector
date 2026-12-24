package org.kylepitcock.legacyconnector.v1_16_5.permission;

import com.mojang.authlib.GameProfile;
import java.util.Collection;
import org.kylepitcock.legacyconnector.v1_16_5.permission.context.IContext;

/** Forge 36's {@code IPermissionHandler}: a permission mod's answer to the nodes mods register. */
public interface IPermissionHandler {
    void registerNode(String node, DefaultPermissionLevel level, String desc);

    Collection<String> getRegisteredNodes();

    boolean hasPermission(GameProfile profile, String node, IContext context);

    String getNodeDescription(String node);
}
