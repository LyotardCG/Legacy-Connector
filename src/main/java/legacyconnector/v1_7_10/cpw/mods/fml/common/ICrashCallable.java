package legacyconnector.v1_7_10.cpw.mods.fml.common;

/** Adds a labelled line to crash reports; the modern one lists it in its system details. */
public interface ICrashCallable extends java.util.concurrent.Callable<String> {
    String getLabel();
}
