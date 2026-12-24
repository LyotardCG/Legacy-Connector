package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import legacyconnector.v1_20_1.net.minecraftforge.fml.IExtensionPoint$DisplayTest;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforgespi.language.IModInfo;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;

/** Forge 47's {@code registerDisplayTest} (issue 645): registers the display test as the container's {@code DisplayTest} extension point, as Forge did. */
class DisplayTest1201Test {
    private static ModContainer container(String id) {
        IModInfo info = (IModInfo) Proxy.newProxyInstance(IModInfo.class.getClassLoader(), new Class<?>[] {IModInfo.class}, (p, m, a) -> switch (m.getName()) {
            case "getModId", "getNamespace", "getDisplayName", "toString" -> id;
            case "hashCode" -> System.identityHashCode(p);
            case "equals" -> p == a[0];
            default -> m.getReturnType() == boolean.class ? false : m.getReturnType() == List.class ? List.of()
                    : m.getReturnType() == java.util.Map.class ? java.util.Map.of() : m.getReturnType() == java.util.Optional.class ? java.util.Optional.empty() : null;
        });
        return new ModContainer(info) {
            @Override
            public IEventBus getEventBus() {
                return BusBuilder.builder().build();
            }
        };
    }

    private static IExtensionPoint$DisplayTest registered(ModContainer c) {
        return c.getCustomExtension(IExtensionPoint$DisplayTest.class).orElseThrow();
    }

    @Test
    void everyFormRegistersTheDisplayTestOnTheContainer() {
        ModContainer a = container("a");
        IExtensionPoint$DisplayTest test = new IExtensionPoint$DisplayTest("1.0", (v, fromServer) -> "1.0".equals(v));
        ForgeApi1201.registerDisplayTest(a, test);
        assertSame(test, registered(a));

        ModContainer b = container("b");
        ForgeApi1201.registerDisplayTest(b, IExtensionPoint$DisplayTest.IGNORE_SERVER_VERSION);
        assertEquals(IExtensionPoint$DisplayTest.IGNORESERVERONLY, registered(b).suppliedVersion().get());
        assertTrue(registered(b).remoteVersionTest().test("anything", true));

        ModContainer c = container("c");
        ForgeApi1201.registerDisplayTest(c, "2.1", (v, fromServer) -> false);
        assertEquals("2.1", registered(c).suppliedVersion().get());
        assertTrue(!registered(c).remoteVersionTest().test("2.1", false));

        ModContainer d = container("d");
        Supplier<String> version = () -> "3";
        ForgeApi1201.registerDisplayTest(d, version, (v, fromServer) -> true);
        assertSame(version, registered(d).suppliedVersion());

        assertEquals("", IExtensionPoint$DisplayTest.IGNORE_ALL_VERSION.get().suppliedVersion().get());
    }

    @Test
    void everyRowOfTheTableNamesAHelperWithItsDescriptor() throws Exception {
        List<String> rows = new ArrayList<>();
        for (String line : java.nio.file.Files.readAllLines(java.nio.file.Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/forge-call-rewrites.tsv"), StandardCharsets.UTF_8)) {
            if (line.contains(".registerDisplayTest(")) rows.add(line);
        }
        assertEquals(12, rows.size(), "four forms on ModLoadingContext, ModContainer and FMLModContainer");
        for (String row : rows) {
            String key = row.split("\t")[0];
            String owner = key.substring(0, key.indexOf(".registerDisplayTest(")).replace('/', '.');
            String desc = key.substring(key.indexOf('('));
            Type[] args = Type.getArgumentTypes(desc);
            boolean found = false;
            for (Method m : ForgeApi1201.class.getMethods()) {
                if (!m.getName().equals("registerDisplayTest") || m.getParameterCount() != args.length + 1) continue;
                if (m.getParameterTypes()[0] != Class.forName(owner)) continue; // the rewrite's descriptor starts with the receiver's own type
                boolean same = true;
                for (int i = 0; i < args.length; i++) same &= Type.getType(m.getParameterTypes()[i + 1]).equals(args[i]);
                found |= same;
            }
            assertTrue(found, "no helper for " + row);
        }
    }
}
