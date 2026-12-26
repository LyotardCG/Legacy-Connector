# Worker nsec2: network handling (2026-12-22, base v0.6.1)

What the code does now, per area; verified by unit tests and the gate only.

- 1.12.2 recipe transfer moves items through the slots' own take and place rules.
- `SimpleChannel` keeps a message's registered direction (Forge 1.15.2 to 1.20.1); messages with one are decoded in the handler, on the main thread.
- 1.6.4 and Beta packets are read on the sides they are registered for.
- Tags in packets have the old size limit (`PeerNbt`); files have none.
- Names out of packets are logged through `PeerNames`.
- 1.7.10 commands see a command block's or function's own level.
- Beta server screens draw once per tick; further inputs of that tick are drawn at its end.
- `LegacyPayload` data sent to a server: 64 KiB, exceptions in `LegacyNetwork.SERVER_BOUND_OF`.
- `LegacyDeserialization` has size limits.

## Server checks owed

```checks
suite smoke-small1710: starts, no "Illegal packet", "Dropped a message of" or "Refused oversized" lines
suite smoke-small1122: starts, same lines absent
suite smoke-small1201: starts; then two sides connected, no "Illegal packet received"
suite b173-mocreatures: GuiSessionSelfTestB173 passes ("B1.7.3 GUI SESSION TEST ... passed")
```

In a client: a 1.12.2 mod's crafting table with JEI's transfer button (one set, and all with shift); a Beta server screen on a remote client.
