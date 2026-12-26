package legacyconnector.v1_7_10.codechicken.lib.config;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * CodeChickenLib's config file: "name=value" lines, child tags in braces or with dots in the name, comments behind '#'. Made and read when
 * constructed, written whenever a tag changes. See {@link ConfigTagParent} for what it was read from.
 */
public class ConfigFile extends ConfigTagParent {
    public static final byte[] crlf = {13, 10};
    public File file;
    private boolean loading;

    public ConfigFile(File file) {
        newlinemode = 2;
        load(file);
    }

    /** For a subclass that loads its file itself. */
    protected ConfigFile() {
    }

    protected void load(File file) {
        try {
            File folder = file.getParentFile();
            if (!folder.exists()) folder.mkdirs();
            if (!file.exists()) file.createNewFile();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        this.file = file;
        loadConfig();
    }

    /** The comment lines at the top belong to the file itself. */
    protected void loadConfig() {
        loading = true;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            while (true) {
                reader.mark(1 << 16); // the original's 2000 characters made a longer first line an error
                String line = reader.readLine();
                if (line == null || !line.startsWith("#")) {
                    reader.reset();
                    loadChildren(reader);
                    break;
                }
                comment = comment == null || comment.isEmpty() ? line.substring(1) : comment + "\n" + line.substring(1);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        loading = false;
    }

    @Override
    public ConfigFile setComment(String header) {
        super.setComment(header);
        return this;
    }

    @Override
    public ConfigFile setSortMode(int mode) {
        super.setSortMode(mode);
        return this;
    }

    @Override
    public String getNameQualifier() {
        return "";
    }

    public static String readLine(BufferedReader reader) throws IOException {
        String line = reader.readLine();
        return line == null ? null : line.replace("\t", "");
    }

    public static void writeLine(PrintWriter writer, String line, int tabs) {
        writer.println("\t".repeat(tabs) + line);
    }

    @Override
    public void saveConfig() {
        if (loading) return;
        try (PrintWriter writer = new PrintWriter(file)) {
            writeComment(writer, 0);
            writeLine(writer, "", 0);
            saveTagTree(writer, 0, "");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean isLoading() {
        return loading;
    }
}
