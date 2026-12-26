package legacyconnector.v1_12_2.net.minecraft.client.main;

import com.mojang.authlib.properties.PropertyMap;
import java.io.File;
import java.net.Proxy;
import legacyconnector.v1_12_2.net.minecraft.client.resources.ResourceIndex;
import legacyconnector.v1_12_2.net.minecraft.client.resources.ResourceIndexFolder;
import legacyconnector.v1_12_2.net.minecraft.util.Session;

/** What 1.12.2's start-up read from the command line (the parameter of {@code Minecraft}'s constructor): a plain holder. */
public class GameConfiguration {
    public final UserInformation userInfo;
    public final DisplayInformation displayInfo;
    public final FolderInformation folderInfo;
    public final GameInformation gameInfo;
    public final ServerInformation serverInfo;

    public GameConfiguration(UserInformation userInfoIn, DisplayInformation displayInfoIn, FolderInformation folderInfoIn, GameInformation gameInfoIn,
            ServerInformation serverInfoIn) {
        userInfo = userInfoIn;
        displayInfo = displayInfoIn;
        folderInfo = folderInfoIn;
        gameInfo = gameInfoIn;
        serverInfo = serverInfoIn;
    }

    public static class DisplayInformation {
        public final int width;
        public final int height;
        public final boolean fullscreen;
        public final boolean checkGlErrors;

        public DisplayInformation(int widthIn, int heightIn, boolean fullscreenIn, boolean checkGlErrorsIn) {
            width = widthIn;
            height = heightIn;
            fullscreen = fullscreenIn;
            checkGlErrors = checkGlErrorsIn;
        }
    }

    public static class FolderInformation {
        public final File gameDir;
        public final File resourcePacksDir;
        public final File assetsDir;
        public final String assetIndex;

        public FolderInformation(File gameDirIn, File resourcePacksDirIn, File assetsDirIn, String assetIndexIn) {
            gameDir = gameDirIn;
            resourcePacksDir = resourcePacksDirIn;
            assetsDir = assetsDirIn;
            assetIndex = assetIndexIn;
        }

        /** The assets by name: through the index file, or without one straight from the folder. */
        public ResourceIndex getAssetsIndex() {
            return assetIndex == null ? new ResourceIndexFolder(assetsDir) : new ResourceIndex(assetsDir, assetIndex);
        }
    }

    public static class GameInformation {
        public final boolean isDemo;
        public final String version;
        public final String versionType;

        public GameInformation(boolean demo, String versionIn, String versionTypeIn) {
            isDemo = demo;
            version = versionIn;
            versionType = versionTypeIn;
        }
    }

    public static class ServerInformation {
        public final String serverName;
        public final int serverPort;

        public ServerInformation(String serverNameIn, int serverPortIn) {
            serverName = serverNameIn;
            serverPort = serverPortIn;
        }
    }

    public static class UserInformation {
        public final Session session;
        public final PropertyMap userProperties;
        public final PropertyMap profileProperties;
        public final Proxy proxy;

        public UserInformation(Session sessionIn, PropertyMap userPropertiesIn, PropertyMap profilePropertiesIn, Proxy proxyIn) {
            session = sessionIn;
            userProperties = userPropertiesIn;
            profileProperties = profilePropertiesIn;
            proxy = proxyIn;
        }
    }
}
