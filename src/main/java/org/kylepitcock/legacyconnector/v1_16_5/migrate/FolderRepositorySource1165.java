package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.io.File;
import java.io.FileFilter;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.PackConstructor1192;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.Packs1192;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.RepositorySource1192;

/**
 * 1.16's {@code FolderRepositorySource} (MCP FolderPackFinder; forward stage A1, mc-classes.tsv): the zip files and pack folders of a directory as
 * packs. 1.16's class was a source of the old shape (it was handed the pack constructor) that took any folder without a pack type; 1.21.1's takes
 * the pack type and a symlink validator, and makes its packs itself. 1.16's algorithm: the folder is created when missing, a pack is a {@code .zip}
 * file or a folder holding {@code pack.mcmeta}, its id is {@code file/<name>}, it is placed on top and not required.
 */
public class FolderRepositorySource1165 implements RepositorySource1192 {
    private static final FileFilter PACK_FILTER = file -> file.isFile() && file.getName().endsWith(".zip")
            || file.isDirectory() && new File(file, "pack.mcmeta").isFile();

    private final File folder;
    private final PackSource packSource;

    public FolderRepositorySource1165(File folder, PackSource packSource) {
        this.folder = folder;
        this.packSource = packSource;
    }

    @Override
    public void loadPacks(Consumer<Pack> consumer, PackConstructor1192 constructor) {
        if (!this.folder.isDirectory()) this.folder.mkdirs();
        File[] files = this.folder.listFiles(PACK_FILTER);
        if (files == null) return;
        for (File file : files) {
            Pack pack = Packs1192.create("file/" + file.getName(), false, resources(file), constructor, Pack.Position.TOP, this.packSource);
            if (pack != null) consumer.accept(pack);
        }
    }

    private static Supplier<PackResources> resources(File file) {
        return file.isDirectory() ? () -> new FolderPackResources1165(file) : () -> PackFiles1165.zip(file);
    }
}
