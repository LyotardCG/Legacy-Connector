package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import java.util.List;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.junit.jupiter.api.Test;

/**
 * A 1.20.1 mod's {@code ModList.getAllScanData()} leaves out the layer's own file. The ATM9 census: the pack's translated Jade 1.20.1 scanned for
 * its plugin annotation, found the layer's Jade plugins (written for native Jade, whose API has {@code IComponentProvider}) and logged
 * "Error loading plugin ... NoClassDefFoundError: snownee/jade/api/IComponentProvider" twice.
 */
class LegacyScanDataView1201Test {
    private static ModFileScanData scanOf(String... modIds) {
        ModFileScanData scan = new ModFileScanData();
        List<IModInfo> mods = new java.util.ArrayList<>();
        for (String id : modIds) {
            mods.add((IModInfo) Proxy.newProxyInstance(IModInfo.class.getClassLoader(), new Class<?>[] {IModInfo.class},
                    (p, m, a) -> switch (m.getName()) {
                        case "getModId" -> id;
                        case "hashCode" -> System.identityHashCode(p);
                        case "equals" -> p == a[0];
                        default -> null;
                    }));
        }
        scan.addModFileInfo((IModFileInfo) Proxy.newProxyInstance(IModFileInfo.class.getClassLoader(), new Class<?>[] {IModFileInfo.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getMods" -> mods;
                    case "hashCode" -> System.identityHashCode(p);
                    case "equals" -> p == a[0];
                    default -> null;
                }));
        return scan;
    }

    @Test
    void theLayersOwnScanDataIsLeftOut() {
        ModFileScanData layer = scanOf(ForgeApiTail1201.LAYER_MOD_ID);
        ModFileScanData jade = scanOf("jade");
        ModFileScanData nativeMod = scanOf("sodium");
        assertEquals(List.of(jade, nativeMod), ForgeApiTail1201.withoutMod(List.of(jade, layer, nativeMod), ForgeApiTail1201.LAYER_MOD_ID));
    }

    @Test
    void aListWithoutTheLayerIsReturnedAsIs() {
        List<ModFileScanData> all = List.of(scanOf("jade"), scanOf("a", "b"));
        assertSame(all, ForgeApiTail1201.withoutMod(all, ForgeApiTail1201.LAYER_MOD_ID));
    }
}
