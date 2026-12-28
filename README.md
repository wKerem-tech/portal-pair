<img src="src/main/resources/assets/portal-pair/icon.png" width="96" align="right" alt="">

# Portal Pair

Tells you where a Nether portal really leads and where to build the other side.

![Screenshot](docs/screenshot.png)

## What it does

- Stand near a portal and see the exact spot in the other dimension where its partner belongs.
- Remembers the portals you have seen and works out which one you will come out of, with the same rules the game uses.
- Warns when a pair is crossed: you go in at A, come out at B, but B leads back to C.
- Type any coordinates to convert them: `800 64 -240`.

## Keys

| Key | What it does |
|---|---|
| O | Open the portal list and converter |

Every key can be changed in Options > Controls.

## How the game links portals

The game divides your Overworld coordinates by 8 (or multiplies Nether coordinates by 8) and looks for the nearest portal around that spot: up to 16 blocks away in the Nether, up to 128 blocks away in the Overworld, measured along each axis. The nearest one in all three directions wins, so **height matters** when two portals are close. If there is none, a new portal is made. Portal Pair does the same sum with the portals you have seen.

## Good to know

- Client side only, works on any server.
- It can only know portals you have been near. A portal you never saw can still be closer to the target.
- Your exact position inside a wide portal can change the result by a block.
- English and Turkish.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 1.21.11.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and the jar from [Releases](https://github.com/wKerem-tech/portal-pair/releases) in your `mods` folder.

## Build

`./gradlew build` needs Java 25 for Gradle and Java 21 for the mod, and puts the jar in `build/libs`. `./gradlew runClientGameTest` starts the real game and plays through the mod; the same test runs on every push.

## License

[MIT](LICENSE). The code was written with [Claude Code](https://claude.com/claude-code).
