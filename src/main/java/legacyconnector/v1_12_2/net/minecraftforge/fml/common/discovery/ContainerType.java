package legacyconnector.v1_12_2.net.minecraftforge.fml.common.discovery;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.ModContainer;

/** What a mod file is: a jar or a folder of classes. */
public enum ContainerType {
    JAR, DIR;

    /**
     * The mods of the file. FML opened it here and searched its classes; the layer has found and translated every mod before a mod runs, so
     * this answers what was found, and a file it did not load has none (its classes could not run untranslated).
     */
    public List<ModContainer> findMods(ModCandidate candidate, ASMDataTable table) {
        return candidate.getContainedMods();
    }
}
