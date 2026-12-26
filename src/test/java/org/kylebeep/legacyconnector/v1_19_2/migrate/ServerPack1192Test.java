package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.resources.server.PackReloadConfig;
import net.minecraft.server.packs.repository.Pack;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/** A hook that cancels {@code setServerPack} keeps the pack out; the answered future ends with the reload. */
class ServerPack1192Test {
    @Test
    void aRefusedPackIsNotUsed() throws Exception {
        Pack refused = Allocated.of(Pack.class), taken = Allocated.of(Pack.class);
        // the game walks the paths backwards
        var paths = List.of(new PackReloadConfig.IdAndPath(new UUID(0, 1), Path.of("taken.zip")), new PackReloadConfig.IdAndPath(new UUID(0, 2), Path.of("refused.zip")));
        List<CompletableFuture<Void>> answers = new ArrayList<>();
        ServerPack1192.Host host = (file, source) -> {
            if (file.getName().equals("refused.zip")) return CompletableFuture.completedFuture(null);
            ServerPack1192.take();
            assertSame(taken, ServerPack1192.serverPack(null), "the field is written before the reload is asked for");
            answers.add(ServerPack1192.reload(null));
            return answers.get(0);
        };
        assertEquals(List.of(taken), ServerPack1192.use(host, paths, List.of(refused, taken), null));
        assertFalse(answers.get(0).isDone());
        ServerPack1192.reloaded();
        assertTrue(answers.get(0).isDone());
        assertEquals(List.of(), ServerPack1192.use(host, List.of(), List.of(), null));
        assertNull(ServerPack1192.serverPack(null));
    }
}
