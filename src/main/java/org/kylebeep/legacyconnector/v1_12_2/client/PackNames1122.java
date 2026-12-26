package org.kylebeep.legacyconnector.v1_12_2.client;

import java.util.AbstractList;
import java.util.List;

/**
 * A list of the modern options' resource pack ids under the names 1.12.2 kept in its options: a pack file by its file name, without the
 * modern {@code file/} in front. A live view; a name put in gets the prefix back when a pack file of that name is there.
 */
public final class PackNames1122 extends AbstractList<String> {
    private static final String FILE = "file/";
    private final List<String> ids;

    public PackNames1122(List<String> ids) {
        this.ids = ids;
    }

    static String name(String id) {
        return id != null && id.startsWith(FILE) ? id.substring(FILE.length()) : id;
    }

    private static String id(String name) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        return mc != null && mc.getResourcePackRepository().getPack(FILE + name) != null ? FILE + name : name;
    }

    @Override
    public String get(int index) {
        return name(ids.get(index));
    }

    @Override
    public int size() {
        return ids.size();
    }

    @Override
    public String set(int index, String name) {
        return name(ids.set(index, id(name)));
    }

    @Override
    public void add(int index, String name) {
        ids.add(index, id(name));
    }

    @Override
    public String remove(int index) {
        return name(ids.remove(index));
    }
}
