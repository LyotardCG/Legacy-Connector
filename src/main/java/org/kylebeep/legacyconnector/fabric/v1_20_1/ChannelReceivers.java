package org.kylebeep.legacyconnector.fabric.v1_20_1;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The receivers of one side, by channel: global ones, and those of a single connection ({@code registerReceiver} while a connection exists). As in Fabric
 * API, a channel that has a receiver keeps it (registering again answers false), and one unregistered for a connection is silent for that connection only.
 */
final class ChannelReceivers<K, H> {
    private final Map<K, H> global = new HashMap<>();
    /** An empty value: the global receiver was taken off this connection. */
    private final Map<Object, Map<K, Optional<H>>> byConnection = new WeakHashMap<>();

    synchronized boolean register(K channel, H handler) {
        return global.putIfAbsent(channel, handler) == null;
    }

    synchronized H unregister(K channel) {
        return global.remove(channel);
    }

    synchronized boolean register(Object connection, K channel, H handler) {
        if (get(connection, channel) != null) return false;
        byConnection.computeIfAbsent(connection, c -> new HashMap<>()).put(channel, Optional.of(handler));
        return true;
    }

    synchronized H unregister(Object connection, K channel) {
        H before = get(connection, channel);
        if (before != null) byConnection.computeIfAbsent(connection, c -> new HashMap<>()).put(channel, Optional.empty());
        return before;
    }

    synchronized H get(Object connection, K channel) {
        Map<K, Optional<H>> own = byConnection.get(connection);
        Optional<H> there = own == null ? null : own.get(channel);
        return there != null ? there.orElse(null) : global.get(channel);
    }

    synchronized Set<K> channels() {
        return new HashSet<>(global.keySet());
    }

    /** The channels a connection has a receiver for. */
    synchronized Set<K> channels(Object connection) {
        Set<K> out = channels();
        byConnection.getOrDefault(connection, Map.of()).forEach((channel, handler) -> {
            if (handler.isPresent()) out.add(channel);
            else out.remove(channel);
        });
        return out;
    }

    synchronized void forget(Object connection) {
        byConnection.remove(connection);
    }
}
