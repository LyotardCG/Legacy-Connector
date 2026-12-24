package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** 1.16's asynchronous download: the body lands in the file with the mod's headers sent; too large fails and leaves no file. */
class HttpUtil1165Test {
    @Test
    void downloadsWithHeadersAndHonoursTheLimit(@TempDir Path dir) throws Exception {
        byte[] body = "servers".getBytes();
        AtomicReference<String> agent = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/list", exchange -> {
            agent.set(exchange.getRequestHeaders().getFirst("X-Test"));
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/list";
            File file = dir.resolve("sub/list.json").toFile();
            HttpUtil1165.downloadTo(file, url, Map.of("X-Test", "yes"), 1024, null, Proxy.NO_PROXY, Runnable::run).get();
            assertArrayEquals(body, Files.readAllBytes(file.toPath()));
            assertEquals("yes", agent.get());

            File small = dir.resolve("small.json").toFile();
            assertThrows(ExecutionException.class, () -> HttpUtil1165.downloadTo(small, url, Map.of(), 3, null, Proxy.NO_PROXY, Runnable::run).get());
            assertFalse(small.exists());
            assertThrows(ExecutionException.class, () -> HttpUtil1165.failedFuture(new java.io.IOException("x")).get());
        } finally {
            server.stop(0);
        }
    }
}
