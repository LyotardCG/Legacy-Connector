package legacyconnector.v1_6_4.facade.net.minecraft.client;

import java.io.File;

/** Facade of the 1.7.10 shim's {@code Minecraft} for 1.4.7 and 1.5.2 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class Minecraft {
    private Minecraft() {}

    /**
     * {@code Minecraft.getAppDir(name)}: the per-user application folder {@code .name} (1.4.7 and 1.5.2 kept saves and configs of
     * {@code minecraft} there). The game directory is the folder of {@code minecraft}; any other name is a sibling folder of it, created on demand.
     */
    public static File getAppDir(String name) {
        File game = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft().mcDataDir;
        if (name == null || name.equals("minecraft") || name.equals(".minecraft")) return game;
        File dir = new File(game.getAbsoluteFile().getParentFile(), name.startsWith(".") ? name : "." + name);
        if (!dir.exists() && !dir.mkdirs() && !dir.exists()) throw new RuntimeException("The working directory could not be created: " + dir);
        return dir;
    }

    /**
     * 1.5.2 {@code installResource(path, file)} (a file of the resources folder or a mod's sound): "sound/...", "newsound/...", "streaming/..." and "music/..." files
     * register as sounds of that name; other kinds (the original's "title" images) are ignored.
     */
    public static void installResource(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self, String path, File file) {
        if (path == null) return;
        int slash = path.indexOf('/');
        if (slash < 0) return;
        String kind = path.substring(0, slash);
        String name = path.substring(slash + 1);
        if (kind.equalsIgnoreCase("sound") || kind.equalsIgnoreCase("newsound") || kind.equalsIgnoreCase("streaming") || kind.equalsIgnoreCase("music")) {
            legacyconnector.v1_6_4.net.minecraft.client.audio.SoundPool.SOUNDS.addSound(name, file);
        }
    }

    /** 1.4.7 {@code isDebugInfoEnabled()}: whether the F3 overlay is on. */
    public static boolean isDebugInfoEnabled(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self) {
        var settings = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$gameSettings(self);
        return settings != null && legacyconnector.v1_7_10.net.minecraft.client.settings.GameSettings.mcc$get$showDebugInfo(settings);
    }

    /** 1.6.4 {@code Minecraft.pointedEntityLiving}: the crosshair's entity when it is a living one (the shim keeps one pointed entity), else null. */
    public static legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase mcc$get$pointedEntityLiving(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self) {
        legacyconnector.v1_7_10.net.minecraft.entity.Entity pointed = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$pointedEntity(self);
        return pointed instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase living ? living : null;
    }

    /** Write of {@code Minecraft.pointedEntityLiving}: the crosshair target is picked by the game every frame (a mod only mirrored it), so a write changes nothing. */
    public static void mcc$set$pointedEntityLiving(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self, legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase value) {
    }

    /**
     * 1.0 to 1.2.5 {@code Minecraft.setWorld(world, message, player)} (the loader names it {@code mcc125$<Feather name>}): single player had no server, so a
     * mod's portal put the player into another dimension by making its world and handing it over here. The integrated server owns the dimensions now and moves
     * the player to the one the world's provider names; the client follows. Null leaves the world. Asking for the dimension the player is in changes nothing.
     */
    public static void mcc125$setWorld(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self, legacyconnector.v1_7_10.net.minecraft.world.World world,
            String message, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player) {
        if (world == null) {
            self.loadWorld(null);
            return;
        }
        var provider = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$get$provider(world);
        if (provider == null) return;
        // a mod's provider may name another number than the one it is registered under
        org.kylebeep.legacyconnector.v1_6_4.bridge.PortalDimensions.travel(
                org.kylebeep.legacyconnector.v1_6_4.bridge.PortalDimensions.idOf(provider.getClass(), provider.dimensionId));
    }

    /**
     * 1.0 to 1.2.5 {@code Minecraft.respawnPlayer(remote, dimension, conqueredEnd)}: gives a dead player their new body. The server decides where (bed, respawn
     * anchor or world spawn), so the dimension is not honoured; a living player is left alone, as the server answers no respawn request of one.
     */
    public static void mcc125$respawnPlayer(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self, boolean remote, int dimension, boolean conqueredEnd) {
        var local = net.minecraft.client.Minecraft.getInstance().player;
        if (local != null) local.respawn();
    }

    /**
     * Forge 1.2.5 {@code Minecraft.usePortal(dimension, teleporter)}: the game's own single player portal with a mod's teleporter. The integrated server owns the
     * dimensions now and moves the player ({@code Teleporter.placeInPortal}, with the eight to one scale of the Nether it applies itself); the client follows.
     * Without a teleporter the player arrives without a portal.
     */
    public static void usePortal(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self, int dimension, legacyconnector.v1_7_10.net.minecraft.world.Teleporter teleporter) {
        org.kylebeep.legacyconnector.v1_6_4.bridge.PortalDimensions.travel(dimension, teleporter);
    }
}
