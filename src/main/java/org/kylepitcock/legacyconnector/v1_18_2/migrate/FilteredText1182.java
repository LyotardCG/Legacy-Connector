package org.kylepitcock.legacyconnector.v1_18_2.migrate;

/**
 * {@code net.minecraft.server.network.TextFilter.FilteredText} of 1.18.2: a chat message as sent and as the server's text filter left it (null when
 * filtered out completely). 1.19 replaced it by a generic {@code FilteredText} with a filter mask; the translator renames the class here
 * ({@code forward/1.18.2/mc-classes.tsv}).
 */
public final class FilteredText1182 {
    public static final FilteredText1182 EMPTY = new FilteredText1182("", "");

    public final String raw;
    public final String filtered;

    public FilteredText1182(String raw, String filtered) {
        this.raw = raw;
        this.filtered = filtered;
    }

    public String getRaw() {
        return raw;
    }

    public String getFiltered() {
        return filtered;
    }

    public static FilteredText1182 passThrough(String text) {
        return new FilteredText1182(text, text);
    }

    public static FilteredText1182 fullyFiltered(String text) {
        return new FilteredText1182(text, "");
    }
}
