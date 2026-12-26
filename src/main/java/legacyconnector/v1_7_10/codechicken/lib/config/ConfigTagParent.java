package legacyconnector.v1_7_10.codechicken.lib.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;

/**
 * A node of a CodeChickenLib config file that has named child tags. Members, defaults and the file format as in the bytecode of
 * CodeChickenLib 1.7.10-1.1.3.140.
 */
public abstract class ConfigTagParent {
    private final TreeMap<String, ConfigTag> childtags = new TreeMap<>();
    public String comment;
    /** 0: tags are written by name, 1: by value. */
    public int sortMode = 0;
    /** Which new tags are written after an empty line: 0 none, 1 the ones with braces, 2 all. */
    public int newlinemode = 1;

    /** Writes the file the tag belongs to. */
    public abstract void saveConfig();

    /** What stands before a child's name in its qualified name: empty for the file, else with a dot at the end. */
    public abstract String getNameQualifier();

    public ConfigTagParent setComment(String comment) {
        this.comment = comment;
        saveConfig();
        return this;
    }

    public ConfigTagParent setSortMode(int mode) {
        sortMode = mode;
        saveConfig();
        return this;
    }

    public ConfigTagParent setNewLineMode(int mode) {
        newlinemode = mode;
        for (ConfigTag tag : childtags.values()) {
            switch (mode) {
                case 0 -> tag.newline = false;
                case 1 -> tag.newline = tag.brace;
                case 2 -> tag.newline = true;
                default -> { }
            }
        }
        saveConfig();
        return this;
    }

    public Map<String, ConfigTag> childTagMap() {
        return childtags;
    }

    public boolean hasChildTags() {
        return !childtags.isEmpty();
    }

    public boolean containsTag(String tagname) {
        return getTag(tagname, false) != null;
    }

    public ConfigTag getNewTag(String tagname) {
        return new ConfigTag(this, tagname);
    }

    /** The tag with the name, dots leading into child tags; a missing one is made. */
    public ConfigTag getTag(String tagname) {
        return getTag(tagname, true);
    }

    public ConfigTag getTag(String tagname, boolean create) {
        int dot = tagname.indexOf('.');
        String head = dot < 0 ? tagname : tagname.substring(0, dot);
        ConfigTag tag = childtags.get(head);
        if (tag == null) {
            if (!create) return null;
            tag = getNewTag(head);
            saveConfig();
        }
        return dot < 0 ? tag : tag.getTag(tagname.substring(dot + 1), create);
    }

    /** Whether there was such a tag (CodeChickenCore's coremod drops an old option this way). */
    public boolean removeTag(String tagname) {
        ConfigTag tag = getTag(tagname, false);
        if (tag == null || tag.parent == null) return false;
        if (((ConfigTagParent) tag.parent).childtags.remove(tagname.substring(tagname.lastIndexOf('.') + 1)) == null) return false;
        saveConfig();
        return true;
    }

    public void addChild(ConfigTag tag) {
        childtags.put(tag.name, tag);
    }

    @SuppressWarnings("unchecked")
    public <T extends ConfigTag> ArrayList<T> getSortedTagList() {
        ArrayList<T> tags = new ArrayList<>();
        for (ConfigTag tag : childtags.values()) tags.add((T) tag);
        tags.sort(new TagOrderComparator(sortMode));
        return tags;
    }

    /** Reads tags up to the closing brace or the end: "name=value", or a name with its children in braces, each brace on a line of its own. */
    public void loadChildren(BufferedReader reader) {
        String comment = "";
        String last = "";
        try {
            for (String line; (line = ConfigFile.readLine(reader)) != null; ) {
                line = line.stripLeading(); // files the layer wrote before 2026-12-23 are indented with spaces and have the brace behind the name
                if (line.startsWith("#")) {
                    comment = comment.isEmpty() ? line.substring(1) : comment + "\n" + line.substring(1);
                } else if (line.contains("=")) {
                    int eq = line.indexOf('=');
                    last = line.substring(0, eq);
                    getTag(last).onLoaded().setComment(comment).setValue(line.substring(eq + 1));
                    comment = "";
                } else if (line.equals("{") || line.endsWith(" {")) {
                    getTag(line.equals("{") ? last : line.substring(0, line.length() - 2)).setComment(comment).useBraces().loadChildren(reader);
                    comment = "";
                    last = "";
                } else if (line.equals("}")) {
                    return;
                } else {
                    last = line;
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void saveTagTree(PrintWriter writer, int tabs, String bracequalifier) {
        boolean first = true;
        for (ConfigTag tag : getSortedTagList()) {
            tag.save(writer, tabs, bracequalifier, first);
            first = false;
        }
    }

    public void writeComment(PrintWriter writer, int tabs) {
        if (comment == null || comment.isEmpty()) return;
        for (String line : comment.split("\n")) ConfigFile.writeLine(writer, "#" + line, tabs);
    }

    /** By position, then the tags without braces first, then by value (sort mode 1, the ones without a value last) or name. */
    public static class TagOrderComparator implements Comparator<ConfigTag> {
        int sortMode;

        public TagOrderComparator(int sortMode) {
            this.sortMode = sortMode;
        }

        @Override
        public int compare(ConfigTag a, ConfigTag b) {
            if (a.position != b.position) return Integer.compare(a.position, b.position);
            if (a.brace != b.brace) return a.brace ? 1 : -1;
            if (sortMode != 1) return a.name.compareTo(b.name);
            if (a.value == null || b.value == null) return a.value == b.value ? 0 : a.value == null ? 1 : -1;
            return a.value.compareTo(b.value);
        }
    }
}
