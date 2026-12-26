package legacyconnector.v1_12_2.mezz.jei.api.search;

import java.util.Set;

/** One search index of the ingredient list (a later continuation of JEI 4, 1.12.2): texts to elements. */
public interface ISearchIndex<T> {
    /** Adds what the text finds to {@code results}. */
    void getSearchResults(String token, Set<T> results);

    void getAllElements(Set<T> results);

    void put(String key, T value);

    String statistics();
}
