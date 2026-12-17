package org.kylepitcock.legacyconnector.loader.tools;

import java.nio.file.Path;
import org.kylepitcock.legacyconnector.loader.LibraryState1201;

/** usage: LibraryState1201Report jar... : prints {@code jar TAB codeOnly|stateful TAB evidence} per 1.20.1 library jar (the detector of the side-by-side fallback). */
public final class LibraryState1201Report {
    private LibraryState1201Report() {}

    public static void main(String[] args) {
        for (String a : args) {
            LibraryState1201.State s = LibraryState1201.classify(Path.of(a));
            System.out.println(Path.of(a).getFileName() + "\t" + (s.codeOnly() ? "codeOnly" : "stateful") + "\t" + String.join(" | ", s.evidence()));
        }
    }
}
