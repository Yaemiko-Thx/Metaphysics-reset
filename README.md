# Metaphysics

Coordinate and Cryptography API for [CC:Tweaked](https://github.com/cc-tweaked/CC-Tweaked) with [Valkyrien Skies 2](https://github.com/ValkyrienSkies/Valkyrien-Skies-2) support.

Repository: https://github.com/Yaemiko-Thx/Metaphysics-reset

## Features

- `coord` / `coordinate` Lua API for CC:Tweaked computers
- Block queries, entity scanning, dimension info
- Valkyrien Skies 2 ship coordinate transformation
- Cryptography API for CC:Tweaked

## Requirements

- Minecraft 1.20.1
- MinecraftForge 47.4.x
- CC:Tweaked 1.120.0
- Valkyrien Skies 2 2.4.11

## Install

1. Download the built jar from the repository Releases (or build it yourself below).
2. Put the jar into the `mods/` folder of a Minecraft Forge 1.20.1 instance, together with CC:Tweaked and Valkyrien Skies 2.

## Build

```bash
./gradlew build
```

The output jar will be in `build/libs/`.

## Lua API examples (CC:Tweaked)

```lua
local pos = coord.getCoord()          -- alias: coordinate
local dim = coord.getSelfDimensionType()
local block = coord.getBlock(0, 64, 0)
local onShip = coord.isOnShipEntity()
local hash = crypto.SHA256HASH("hello") -- alias: cryptography
```

Available API names: `coord` / `coordinate`, `coordPCA` / `coordinatePCA` (pocket computers), `crypto` / `cryptography`.

## Development Setup

1. Clone this repository
2. Place the required deobf jars into `libs/` (see below)
3. Run `./gradlew genIntellijRuns` (IntelliJ) or `./gradlew eclipse` (Eclipse)
4. Import into your IDE

### Required libs (not included due to licensing)

| File | Source |
|------|--------|
| `valkyrienskies-120-forge-2.4.11-deobf.jar` | Deobfuscate from Valkyrien Skies 2 release |
| `vs-core-api-1.1.0.jar` | VS-Core API |
| `cc-tweaked-1.20.1-forge-1.120.0-deobf.jar` | Deobfuscate from CC:Tweaked release |

## License

[AGPL-3.0](LICENSE)
