<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmLevels: levels on as many tracks as you want" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-levels/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-levels%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-levels/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-levels/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmLevels** gives players experience and levels on as many tracks as a server wants: a global one, a mining one,
a combat one, or any other. Events decide what pays into which track, every track has its own ladder and rewards,
and a finished track can be prestiged for a permanent bonus. Every track, window and line a player reads is a plain
file, in seven languages.

One jar, nothing else required. PlaceholderAPI and the economy plugins are used when present.

**[Download](https://github.com/UXPLIMA/uxm-levels/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmlevels)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-levels/issues)**

## What it does

### A ladder per track

<img src="docs/images/menu.jpg" alt="The levels window with the global track hovered, showing level 12 of 100, progress into the level and the multiplier" width="100%">

Each track is one file under `tracks/` with its own name, icon and top level. Global, mining and combat ship as
examples. A track can show itself on the experience bar, a boss bar or the action bar.

### Earned by playing

Events pay into a track for playtime, mining, combat, fishing, eating, crafting or chat, as a fixed amount or a
range, with a chance and a cooldown. Blocks a player placed pay nothing when broken. Global, permission, timed and
prestige multipliers stack, and `/uxmlevels boost` starts a timed one.

### Rewards on the way

<img src="docs/images/rewards.jpg" alt="The rewards window with the starter kit hovered, needing level 5 and ready to claim" width="100%">

Each track lists rewards at set levels, claimed from its window. A player at the top can prestige the track, start
it again and keep a permanent bonus. `/levels top` ranks players on each track.

## Install

Download `uxmLevels-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-levels/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/` and start the server. Paper or Folia 26.2 or later, Java 25.
More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmlevels).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0
