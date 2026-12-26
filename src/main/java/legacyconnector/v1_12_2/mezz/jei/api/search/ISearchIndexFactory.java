package legacyconnector.v1_12_2.mezz.jei.api.search;

/** Makes the search indexes of the ingredient list (a later continuation of JEI 4, 1.12.2). */
@FunctionalInterface
public interface ISearchIndexFactory {
    <T> ISearchIndex<T> createSearchIndex();
}
