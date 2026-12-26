package org.kylebeep.legacyconnector.compat.jei;

import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Consumer;
import mezz.jei.api.registration.IAdvancedSearchRegistration;
import mezz.jei.api.search.ISearchStorage;
import mezz.jei.api.search.ISearchStorageFactory;
import legacyconnector.v1_12_2.mezz.jei.api.search.ISearchIndex;
import legacyconnector.v1_12_2.mezz.jei.api.search.ISearchIndexFactory;

/** A legacy plugin's search index (other scripts typed in Latin letters) as the modern JEI's search storage. */
final class Jei1122Search {
    private Jei1122Search() {}

    static void replace(IAdvancedSearchRegistration registration, ISearchIndexFactory factory) {
        legacyconnector.v1_12_2.mezz.jei.util.ErrorUtil.checkNotNull(factory, "factory");
        registration.replaceSearchStorage(new ISearchStorageFactory() {
            @Override
            public <T> ISearchStorage<T> createSearchStorage() {
                return new Storage<>(factory.createSearchIndex());
            }
        });
    }

    record Storage<T>(ISearchIndex<T> index) implements ISearchStorage<T> {
        private static <T> Set<T> results() {
            return Collections.newSetFromMap(new IdentityHashMap<>());
        }

        @Override
        public void getSearchResults(String token, Consumer<Collection<T>> consumer) {
            Set<T> found = results();
            index.getSearchResults(token, found);
            consumer.accept(found);
        }

        @Override
        public void getAllElements(Consumer<Collection<T>> consumer) {
            Set<T> found = results();
            index.getAllElements(found);
            consumer.accept(found);
        }

        @Override
        public void put(String key, T value) {
            index.put(key, value);
        }

        @Override
        public String statistics() {
            return index.statistics();
        }
    }
}
