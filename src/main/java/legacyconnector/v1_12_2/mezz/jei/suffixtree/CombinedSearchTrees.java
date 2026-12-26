package legacyconnector.v1_12_2.mezz.jei.suffixtree;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.ArrayList;
import java.util.List;

/** JEI 4's (1.12.2) search over several indexes at once: what any of them finds. Search mods extend it to put their own search in front. */
public class CombinedSearchTrees implements ISearchTree {
    private final List<ISearchTree> searchTrees = new ArrayList<>();

    @Override
    public IntSet search(String word) {
        IntSet found = new IntOpenHashSet();
        for (ISearchTree tree : searchTrees) found.addAll(tree.search(word));
        return found;
    }

    public void addSearchTree(ISearchTree searchTree) {
        searchTrees.add(searchTree);
    }
}
