package legacyconnector.v1_12_2.net.minecraftforge.common;

import java.io.File;
import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.world.MinecraftException;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import legacyconnector.v1_12_2.net.minecraft.world.WorldServer;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.storage.IChunkLoader;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.template.TemplateManager;
import legacyconnector.v1_12_2.net.minecraft.world.storage.IPlayerFileData;
import legacyconnector.v1_12_2.net.minecraft.world.storage.ISaveHandler;
import legacyconnector.v1_12_2.net.minecraft.world.storage.WorldInfo;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLLog;

/**
 * Forge's save handler of one dimension: map data files are in the dimension's own folder ({@code DIM-1/data/<name>.dat}), the rest is the world's handler.
 * As in 1.12.2; 1.8.9's class is the same but for the VILLAGES_END copy, which it does not have.
 */
public class WorldSpecificSaveHandler implements ISaveHandler {
    private WorldServer world;
    private ISaveHandler parent;
    private File dataDir;

    public WorldSpecificSaveHandler(WorldServer world, ISaveHandler parent) {
        this.world = world;
        this.parent = parent;
    }

    @Override
    public WorldInfo loadWorldInfo() {
        return parent.loadWorldInfo();
    }

    @Override
    public void checkSessionLock() throws MinecraftException {
        parent.checkSessionLock();
    }

    @Override
    public IChunkLoader getChunkLoader(WorldProvider provider) {
        return parent.getChunkLoader(provider);
    }

    @Override
    public void saveWorldInfoWithPlayer(WorldInfo info, NBTTagCompound player) {
        parent.saveWorldInfoWithPlayer(info, player);
    }

    @Override
    public void saveWorldInfo(WorldInfo info) {
        parent.saveWorldInfo(info);
    }

    @Override
    public IPlayerFileData getPlayerNBTManager() {
        return parent.getPlayerNBTManager();
    }

    @Override
    public void flush() {
        parent.flush();
    }

    @Override
    public File getWorldDirectory() {
        return parent.getWorldDirectory();
    }

    /** The folder is only made on the first question, as Forge does. */
    @Override
    public File getMapFileFromName(String name) {
        if (dataDir == null) {
            dataDir = new File(world.getChunkSaveLocation(), "data");
            dataDir.mkdirs();
        }
        File file = org.kylebeep.legacyconnector.core.SafePaths.insideOrFlat(dataDir, name + ".dat");
        if (!file.exists()) {
            switch (world.getProvider().getDimension()) {
                case -1 -> {
                    if (name.equalsIgnoreCase("FORTRESS")) copyFile(name, file);
                }
                case 1 -> {
                    if (name.equalsIgnoreCase("VILLAGES_END")) copyFile(name, file);
                }
                default -> {
                }
            }
        }
        return file;
    }

    private void copyFile(String name, File to) {
        File from = parent.getMapFileFromName(name);
        if (!from.exists()) return;
        try {
            com.google.common.io.Files.copy(from, to);
        } catch (IOException e) {
            FMLLog.log.error("A critical error occurred copying {} to world specific dat folder - new file will be created.", from.getName(), e);
        }
    }

    @Override
    public TemplateManager getStructureTemplateManager() {
        return parent.getStructureTemplateManager();
    }
}
