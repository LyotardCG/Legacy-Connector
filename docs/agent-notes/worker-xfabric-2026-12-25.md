# Fabric leftovers (worker xfabric, 2026-12-25)

Took over `wip/fabric19-1225` and `wip/fabric1165-1225` onto master: recipe viewer pages of Fabric mods, added reach and step height, mod horse slot test,
Fabric 1.16.5 groundwork (`docs/wiki/Fabric-1.16.5.md`). Unit tests run with javac offline; no Gradle build (new: `genFabricNames1165`), nothing run in a game.

Open: no scenario or mod for Reach Entity Attributes / Step Height Entity Attribute or for the recipe viewer plugins; the mixin targets were checked against
JEI 19.76, EMI 1.1.24 and REI 16.0 for 1.21.1 only.

## Server checks owed

```checks
check: Fabric 1.16.5 mods start through Sinytra Connector
suite: fabric1165-a
expect-log: Fabric 1\.20\.1 mods: (?:[5-9]|\d\d+) loaded
reject-log: This build has no intermediary names
```

On a client (GitHub): scenarios `horse1201-slots`, `fabric1165-blocks-a`, `fabric1201-blocks-a`, `fabric1192-blocks-a`.
