package legacyconnector.v1_12_2.net.minecraft.client.resources;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

/** A resource pack in a folder. */
public class FolderResourcePack extends AbstractResourcePack {
    public FolderResourcePack(File folder) {
        super(folder);
    }

    /** Whether the file's real name on disk ends in {@code name}, so a name in another case finds nothing on Windows either. */
    protected static boolean validatePath(File file, String name) throws IOException {
        String path = file.getCanonicalPath();
        return (File.separatorChar == '\\' ? path.replace('\\', '/') : path).endsWith(name);
    }

    /** The pack's file of that name, or null; never one outside the pack's folder. */
    protected File getFile(String name) {
        File file = org.kylebeep.legacyconnector.core.SafePaths.inside(resourcePackFile, name);
        try {
            return file != null && file.isFile() && validatePath(file, name) ? file : null;
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    protected InputStream getInputStreamByName(String name) throws IOException {
        File file = getFile(name);
        if (file == null) throw new ResourcePackFileNotFoundException(resourcePackFile, name);
        return new java.io.BufferedInputStream(new java.io.FileInputStream(file));
    }

    @Override
    protected boolean hasResourceName(String name) {
        return getFile(name) != null;
    }

    @Override
    public Set<String> getResourceDomains() {
        Set<String> out = new HashSet<>();
        File[] dirs = new File(resourcePackFile, "assets/").listFiles(File::isDirectory);
        if (dirs != null) {
            for (File dir : dirs) {
                String name = getRelativeName(new File(resourcePackFile, "assets/"), dir);
                if (name.endsWith("/")) name = name.substring(0, name.length() - 1);
                if (name.equals(name.toLowerCase(java.util.Locale.ROOT))) out.add(name);
                else logNameNotLowercase(name);
            }
        }
        return out;
    }
}
