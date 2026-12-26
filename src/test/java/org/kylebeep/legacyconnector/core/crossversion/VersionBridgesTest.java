package org.kylebeep.legacyconnector.core.crossversion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Declared version bridges: a target names the hosted release's item by path and meta in the bridge's namespace, or by a full name, with
 * alternatives tried in order (a 1.7.10 subtype whose 1.12.2 item moved between releases); and no bridge answers isModLoaded unless declared.
 */
class VersionBridgesTest {
    private static final VersionBridges.Bridge BRIDGE = new VersionBridges.Bridge("1.7.10", "SomeMod", "Some Mod", "1.0", "1.12.2", "somemod", Map.of(), Map.of());

    @Test
    void targetsNameTheHostedItemsInOrder() {
        assertEquals(List.of("somemod:item_material:14"), names("item_material:14"));
        assertEquals(List.of("somemod:item_power_conduit:1", "somemod:item_power_conduit_enhanced:0"),
                names("item_power_conduit:1|item_power_conduit_enhanced:0"));
        assertEquals(List.of("other:thing:3"), names("Other:thing:3"));
        // malformed options are left out
        assertEquals(List.of("somemod:ok:0"), names("nometa|a:b:c:d:1|bad:x|ok:0"));
        // a modern id, for what the hosted version has no item name for
        assertEquals(List.of("=somemod:hootch_bucket", "somemod:bucket:2"), names("=somemod:hootch_bucket|bucket:2"));
    }

    @Test
    void anUndeclaredModIsNotLoadedByData() {
        assertFalse(VersionBridges.loaded("1.7.10", "NotDeclaredAnywhere"));
        assertFalse(VersionBridges.loaded("1.7.10", null));
    }

    private static List<String> names(String target) {
        return VersionBridges.options(BRIDGE, target).stream().map(Object::toString).toList();
    }
}
