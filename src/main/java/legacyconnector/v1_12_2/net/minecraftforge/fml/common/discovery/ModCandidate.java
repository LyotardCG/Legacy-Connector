package legacyconnector.v1_12_2.net.minecraftforge.fml.common.discovery;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.ModContainer;

/** One mod file as FML's discovery saw it: its classes (internal names), packages and mods. */
public class ModCandidate {
    private final File modContainer;
    private final Set<String> classList = new LinkedHashSet<>();
    private final List<String> packages = new ArrayList<>();

    private final File classPathRoot;
    private final ContainerType sourceType;
    private final boolean classpath;
    private final boolean isMinecraft;

    public ModCandidate(File modContainer) {
        this(modContainer, modContainer, modContainer != null && modContainer.isDirectory() ? ContainerType.DIR : ContainerType.JAR);
    }

    public ModCandidate(File classPathRoot, File modContainer, ContainerType sourceType) {
        this(classPathRoot, modContainer, sourceType, false, false);
    }

    public ModCandidate(File classPathRoot, File modContainer, ContainerType sourceType, boolean isMinecraft, boolean classpath) {
        this.classPathRoot = classPathRoot;
        this.modContainer = modContainer;
        this.sourceType = sourceType;
        this.isMinecraft = isMinecraft;
        this.classpath = classpath;
    }

    public File getClassPathRoot() {
        return classPathRoot;
    }

    public ContainerType getSourceType() {
        return sourceType;
    }

    /** The mods of the file ({@link ContainerType#findMods}). */
    public List<ModContainer> explore(ASMDataTable table) {
        return sourceType.findMods(this, table);
    }

    /** Notes a class file of the candidate by its path ({@code a/b/C.class}). */
    public void addClassEntry(String name) {
        mcc$addClass(name.substring(0, name.lastIndexOf('.')));
    }

    void mcc$addClass(String internalName) {
        classList.add(internalName);
        int slash = internalName.lastIndexOf('/');
        if (slash > 0) {
            String pkg = internalName.substring(0, slash).replace('/', '.');
            if (!packages.contains(pkg)) packages.add(pkg);
        }
    }

    public File getModContainer() {
        return modContainer;
    }

    public Set<String> getClassList() {
        return classList;
    }

    public List<String> getContainedPackages() {
        return packages;
    }

    public List<ModContainer> getContainedMods() {
        List<ModContainer> out = new ArrayList<>();
        if (modContainer == null) return out;
        for (ModContainer c : Loader.instance().getActiveModList()) {
            if (modContainer.equals(c.getSource())
                    || c instanceof org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122 l && modContainer.equals(l.record().sourceFile().toFile())) out.add(c);
        }
        return out;
    }

    public boolean isClasspath() {
        return classpath;
    }

    public boolean isMinecraftJar() {
        return isMinecraft;
    }
}
