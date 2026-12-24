package legacyconnector.v1_12_2.net.minecraftforge.fml.client;

import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.entity.EntityPlayerSP;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreen;
import legacyconnector.v1_12_2.net.minecraft.client.multiplayer.WorldClient;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** FML's client side: the client, its player and world, screens, and texture error tracking. */
public class FMLClientHandler {
    private static final FMLClientHandler INSTANCE = new FMLClientHandler();

    /** FML's records of textures that failed to load (private; mods read them by reflection to report broken textures: Blood Magic). They stay empty here. */
    @SuppressWarnings("unused")
    private final com.google.common.collect.SetMultimap<String, ResourceLocation> missingTextures = com.google.common.collect.HashMultimap.create();
    @SuppressWarnings("unused")
    private final java.util.Set<String> badTextureDomains = new java.util.HashSet<>();

    /** FML's list of the game's default resource packs, the same list as {@code Minecraft.defaultResourcePacks} (Fence Overhaul adds to it by reflection). */
    private java.util.List<legacyconnector.v1_12_2.net.minecraft.client.resources.IResourcePack> resourcePackList;

    public static FMLClientHandler instance() {
        if (INSTANCE.resourcePackList == null) {
            try {
                INSTANCE.resourcePackList = mcc$withModPacks(INSTANCE.getClient().mcc$defaultResourcePacks());
            } catch (RuntimeException | LinkageError e) {
                // no client yet
            }
        }
        return INSTANCE;
    }

    /**
     * 1.12 FML put one pack per mod jar in this list; GeckoLib 3 enumerates it to find every geo/animation file. The mod packs are
     * only listed here, not served (the layer serves mod assets itself, translated); adds still go to the game's default packs.
     */
    private static java.util.List<legacyconnector.v1_12_2.net.minecraft.client.resources.IResourcePack> mcc$withModPacks(
            java.util.List<legacyconnector.v1_12_2.net.minecraft.client.resources.IResourcePack> defaults) {
        java.util.List<legacyconnector.v1_12_2.net.minecraft.client.resources.IResourcePack> mods = new java.util.ArrayList<>();
        return new java.util.AbstractList<>() {
            private void fill() {
                if (!mods.isEmpty()) return;
                for (var mod : legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.instance().getActiveModList()) {
                    java.io.File jar = mod.getSource();
                    if (jar == null || !jar.isFile()) continue;
                    var pack = new legacyconnector.v1_12_2.net.minecraft.client.resources.FileResourcePack(jar);
                    pack.hasResourceName("pack.mcmeta"); // opens the zip: readers take it from the field
                    mods.add(pack);
                }
            }
            @Override public legacyconnector.v1_12_2.net.minecraft.client.resources.IResourcePack get(int i) {
                fill();
                return i < mods.size() ? mods.get(i) : defaults.get(i - mods.size());
            }
            @Override public int size() { fill(); return mods.size() + defaults.size(); }
            @Override public void add(int i, legacyconnector.v1_12_2.net.minecraft.client.resources.IResourcePack pack) { defaults.add(pack); }
            @Override public legacyconnector.v1_12_2.net.minecraft.client.resources.IResourcePack remove(int i) {
                fill();
                return i < mods.size() ? mods.remove(i) : defaults.remove(i - mods.size());
            }
        };
    }

    public Minecraft getClient() {
        return Minecraft.getMinecraft();
    }

    public EntityPlayerSP getClientPlayerEntity() {
        return Minecraft.mcc$get$player(getClient());
    }

    public WorldClient getWorldClient() {
        return Minecraft.mcc$get$world(getClient());
    }

    /** OptiFine does not exist for this game; mods use this to switch off their workarounds. */
    /** Lines the title screen adds to its branding: none (the layer has no optifine container to name). */
    public java.util.List<String> getAdditionalBrandingInformation() {
        return java.util.Collections.emptyList();
    }

    public boolean hasOptifine() {
        return false;
    }

    /** Shows the screen when the player is the client's own player (FML ignored other players). */
    public void displayGuiScreen(EntityPlayer player, GuiScreen gui) {
        if (player == null || player == getClientPlayerEntity()) getClient().displayGuiScreen(gui);
    }

    public void showGuiScreen(Object clientGuiElement) {
        if (clientGuiElement instanceof GuiScreen gui) getClient().displayGuiScreen(gui);
    }

    public GuiScreen getCurrentScreen() {
        return Minecraft.mcc$get$currentScreen(getClient());
    }

    public boolean isGUIOpen(Class<? extends GuiScreen> gui) {
        GuiScreen current = getCurrentScreen();
        return current != null && gui != null && current.getClass() == gui;
    }

    public void trackMissingTexture(ResourceLocation resourceLocation) {
        org.slf4j.LoggerFactory.getLogger("LegacyConnector/Textures").debug("Legacy mod texture missing: {}", resourceLocation);
    }

    public void trackBrokenTexture(ResourceLocation resourceLocation, String error) {
        org.slf4j.LoggerFactory.getLogger("LegacyConnector/Textures").debug("Legacy mod texture broken: {} ({})", resourceLocation, error);
    }

    public boolean isLoading() {
        return net.minecraft.client.Minecraft.getInstance().getOverlay() != null;
    }

    public void refreshResources() {
        org.kylepitcock.legacyconnector.core.client.LegacyResourceRefresh.request();
    }

    public legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side getSide() {
        return legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side.CLIENT;
    }

    public legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side getEffectiveSide() {
        return net.minecraft.client.Minecraft.getInstance().isSameThread() ? legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side.CLIENT
                : legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side.SERVER;
    }

    public java.io.File getSavesDir() {
        return net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get().resolve("saves").toFile();
    }

    public String getCurrentLanguage() {
        return net.minecraft.client.Minecraft.getInstance().options.languageCode;
    }
    /** The config screen factory of a mod (its {@code @Mod(guiFactory)}, or Forge's default screen for {@code @Config} mods). */
    public IModGuiFactory getGuiFactoryFor(legacyconnector.v1_12_2.net.minecraftforge.fml.common.ModContainer selectedMod) {
        return selectedMod == null ? null : org.kylepitcock.legacyconnector.v1_12_2.client.ConfigScreens1122.factoryFor(selectedMod.getModId());
    }

    /** Reloads the resource packs; the modern game reloads everything (Forge's selective reload has no counterpart). */
    public void refreshResources(legacyconnector.v1_12_2.net.minecraftforge.client.resource.IResourceType... inclusion) {
        refreshResources();
    }

    public legacyconnector.v1_12_2.net.minecraft.network.NetworkManager getClientToServerNetworkManager() {
        var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
        return connection == null ? null : legacyconnector.v1_12_2.net.minecraft.network.NetworkManager.mcc$of(connection.getConnection());
    }

    /** The integrated server while playing single player (null on a remote server). */
    public legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer getServer() {
        return net.minecraft.client.Minecraft.getInstance().hasSingleplayerServer() ? legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer.mcc$instance() : null;
    }

    /** FML drew its own loading or error screen here; the modern game has its own loading overlay, so nothing is drawn. */
    public boolean handleLoadingScreen(legacyconnector.v1_12_2.net.minecraft.client.gui.ScaledResolution scaledResolution) {
        return false;
    }

    /** Rebuilds the world's chunk meshes (after a mod changed how its blocks render). */
    public void reloadRenderers() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.levelRenderer != null) mc.levelRenderer.allChanged();
    }

    // ------------------------------------------------------------------ area R2b

    /**
     * Forge started a fresh table of the servers' mod lists before a server list or a direct connection (filled by the pings); the modern
     * server list keeps its own, so there is nothing to reset.
     */
    public void setupServerList() {
    }

    /** Connects to a server from a screen (the game's connecting screen; back to the screen when it fails). */
    public void connectToServer(GuiScreen guiMultiplayer, legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData serverEntry) {
        if (serverEntry == null) return;
        org.kylepitcock.legacyconnector.v1_12_2.client.Minecraft1122.connect(guiMultiplayer, serverEntry.serverIP, serverEntry);
    }

    /** FML's packs by mod id: one per mod, also in {@link #resourcePackList} (mods insert their own packs next to theirs by index). */
    private final java.util.Map<String, legacyconnector.v1_12_2.net.minecraft.client.resources.IResourcePack> resourcePackMap = new java.util.concurrent.ConcurrentHashMap<>();

    /** The resource pack of a mod's files (its jar or folder), or null for an unknown mod. */
    public legacyconnector.v1_12_2.net.minecraft.client.resources.IResourcePack getResourcePackFor(String modId) {
        if (modId == null) return null;
        var known = resourcePackMap.get(modId);
        if (known != null) return known;
        var pack = mcc$newPack(modId);
        if (pack == null) return null;
        var first = resourcePackMap.putIfAbsent(modId, pack);
        if (first != null) return first;
        try {
            if (legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().getResourceManager()
                    instanceof legacyconnector.v1_12_2.net.minecraft.client.resources.SimpleReloadableResourceManager manager) manager.mcc$addModPack(pack);
        } catch (RuntimeException | LinkageError e) {
            // no client resource manager yet: the pack is still in the list
        }
        var list = resourcePackList;
        if (list != null) {
            synchronized (list) {
                if (!list.contains(pack)) list.add(pack);
            }
        }
        return pack;
    }

    private legacyconnector.v1_12_2.net.minecraft.client.resources.IResourcePack mcc$newPack(String modId) {
        // a legacy mod: FML's pack over its jar or folder, which knows its mod container
        var legacy = modId == null ? null : legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.instance().getIndexedModList().get(modId);
        if (legacy != null && legacy.getSource() != null && legacy.getSource().exists()) {
            return legacy.getSource().isDirectory() ? new FMLFolderResourcePack(legacy) : new FMLFileResourcePack(legacy);
        }
        var file = modId == null ? null : net.minecraftforge.fml.ModList.get().getModFileById(modId);
        if (file == null) return null;
        java.io.File path = file.getFile().getFilePath().toFile();
        return path.isDirectory() ? new legacyconnector.v1_12_2.net.minecraft.client.resources.FolderResourcePack(path)
                : new legacyconnector.v1_12_2.net.minecraft.client.resources.FileResourcePack(path);
    }

    /** Opens a world of the world list, as its Play button does (the game asks itself about backups and experimental settings). */
    public void tryLoadExistingWorld(legacyconnector.v1_12_2.net.minecraft.client.gui.GuiWorldSelection selectWorldGUI,
            legacyconnector.v1_12_2.net.minecraft.world.storage.WorldSummary comparator) {
        if (comparator == null) return;
        getClient().launchIntegratedServer(comparator.getFileName(), comparator.getDisplayName(), null);
    }
}
