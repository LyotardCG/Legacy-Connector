package legacyconnector.v1_12_2.mezz.jei.suffixtree;

/** JEI 4's (1.12.2) text index: the numbers of the entries that hold a text. */
public interface ISearchTree {
    it.unimi.dsi.fastutil.ints.IntSet search(String word);
}
