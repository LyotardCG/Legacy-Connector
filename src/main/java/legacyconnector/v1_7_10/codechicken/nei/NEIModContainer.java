package legacyconnector.v1_7_10.codechicken.nei;

import java.util.LinkedList;
import legacyconnector.v1_7_10.codechicken.nei.api.IConfigureNEI;
import legacyconnector.v1_7_10.cpw.mods.fml.common.DummyModContainer;
import legacyconnector.v1_7_10.cpw.mods.fml.common.ModMetadata;

/** NEI's mod container. NEI itself is not loaded; the type holds the list of the NEI plugins that ran. */
public class NEIModContainer extends DummyModContainer {
    /** The plugins whose {@code loadConfig()} went through, in that order. Mods call it again on theirs after a change of their settings. */
    public static LinkedList<IConfigureNEI> plugins = new LinkedList<>();

    public NEIModContainer() {
        super(new ModMetadata());
    }
}
