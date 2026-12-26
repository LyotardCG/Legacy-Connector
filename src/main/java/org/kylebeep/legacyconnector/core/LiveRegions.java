package org.kylebeep.legacyconnector.core;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;
import net.minecraft.world.level.chunk.storage.RegionFileVersion;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Reading the region files of the running world for old mods that open them themselves (map mods). The game keeps these files open and writes them:
 * a second writer would destroy chunks. So nothing here writes, creates or keeps a file open, and the table is read again for every chunk, since the
 * game moves chunks about. An open file may end anywhere: the game fills up its last sector only when it closes the file.
 */
public final class LiveRegions {
    private static final int SECTOR = 4096;

    /** The folder of the running world, null when none runs. A test puts its own here. */
    static volatile Supplier<Path> world = () -> {
        var server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : server.getWorldPath(LevelResource.ROOT);
    };

    private LiveRegions() {}

    /** Whether the game may have this file open: it lies in the chunk folder of a dimension of the running world, loaded or not. */
    public static boolean gameOwns(File file) {
        Path root = world.get();
        Path folder = file.getAbsoluteFile().getParentFile() == null ? null : file.getAbsoluteFile().getParentFile().toPath();
        if (root == null || folder == null) return false;
        Path inside;
        try {
            root = root.toRealPath();
            Path there = folder.normalize(); // the part of the path that exists: a dimension may not have its folder yet
            while (there != null && !Files.exists(there)) there = there.getParent();
            if (there == null) return false;
            folder = there.toRealPath().resolve(there.relativize(folder.normalize()));
            if (!folder.startsWith(root)) return false;
            inside = root.relativize(folder);
        } catch (IOException | RuntimeException e) {
            return false;
        }
        // DimensionType.getStorageFolder: the world's folder itself, DIM-1, DIM1, dimensions/<namespace>/<path>
        String path = inside.toString().replace('\\', '/');
        return path.equals("region") || path.equals("DIM-1/region") || path.equals("DIM1/region") || path.startsWith("dimensions/") && path.endsWith("/region");
    }

    private static int entry(RandomAccessFile in, int x, int z) throws IOException {
        if (in.length() < SECTOR) return 0;
        in.seek(4L * (x + z * 32));
        return in.readInt();
    }

    /** Whether the table has the chunk (coordinates inside the region, 0 to 31). */
    public static boolean has(File file, int x, int z) {
        if (!file.isFile()) return false;
        try (var in = new RandomAccessFile(file, "r")) {
            return entry(in, x, z) != 0;
        } catch (IOException e) {
            return false;
        }
    }

    /** The chunk's data, unpacked (the present game's own format), or null when it is not saved or cannot be read. */
    public static DataInputStream read(File file, int x, int z) {
        if (!file.isFile()) return null;
        try (var in = new RandomAccessFile(file, "r")) {
            int entry = entry(in, x, z);
            if (entry == 0) return null;
            in.seek((long) (entry >>> 8) * SECTOR);
            int length = in.readInt();
            if (length <= 0 || length > SECTOR * (entry & 255)) return null;
            int format = in.readUnsignedByte();
            byte[] data;
            if ((format & 128) != 0) { // too big for a region file: in a file of its own
                String[] name = file.getName().split("\\.");
                int regionX = Integer.parseInt(name[1]);
                int regionZ = Integer.parseInt(name[2]);
                data = Files.readAllBytes(file.toPath().resolveSibling("c." + (regionX * 32 + x) + "." + (regionZ * 32 + z) + ".mcc"));
            } else {
                data = new byte[length - 1];
                in.readFully(data);
            }
            var version = RegionFileVersion.fromId(format & 127);
            if (version == null) return null;
            InputStream unpacked = version.wrap(new ByteArrayInputStream(data));
            return new DataInputStream(unpacked);
        } catch (IOException | RuntimeException e) {
            return null; // saved anew while it was read
        }
    }
}
