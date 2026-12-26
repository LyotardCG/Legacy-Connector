package legacyconnector.v1_12_2.mezz.jei.api;

/** An API a later continuation of JEI 4 (1.12.2) added: another search index for the ingredient list. */
public interface IAdvancedSearchRegistry {
    /** Every index of the list is made by this factory from now on. */
    void replaceIndex(legacyconnector.v1_12_2.mezz.jei.api.search.ISearchIndexFactory factory);
}
