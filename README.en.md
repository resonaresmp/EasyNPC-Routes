# EasyNPC: Routes

[Русский](README.md) · **English**

A [EasyNPC](https://www.curseforge.com/minecraft/mc-mods/easy-npc) add-on (Forge 1.20.1) that adds a proper route / patrol system for NPCs.

Drop points with a wand and the NPC walks them — obstacle-aware, with pauses, modes and a clear in-world preview of the path.

## Features

- **Smart walking** — NPCs avoid obstacles and don't move in perfectly straight lines. If a point is temporarily unreachable they skip it and keep going instead of freezing.
- **Chunk loading** — the chunks around a walking NPC stay loaded, so it happily walks through otherwise-unloaded terrain.
- **Modes** — loop, back & forth, once.
- **Per-point pauses** — every point has its own wait time, set in the menu.
- **Persistence** — routes survive a world restart.
- **Visualization** — the NPC's actual path, point markers and their numbers (`#1`, `#2`, …) are drawn in the world, each NPC in its own colour. Only visible while you hold the wand, so it never bothers players.
- **Handy menu** — mode plus a point list with individual pauses, insertion and deletion.
- **9 languages** — RU, EN, UK, DE, FR, ES, PT-BR, ZH-CN (UI and tooltips).

## Requirements

- Minecraft **1.20.1**
- Minecraft Forge **47.x**
- **EasyNPC** (Bd-EasyNPC) **6.x** — required dependency

## Installation

1. Install Forge 1.20.1 and EasyNPC.
2. Drop `easynpcroutes-x.x.jar` into your `mods` folder.
3. Done — a creative tab **EasyNPC: Routes** with the **Route Tool** appears.

## How to use

Grab the **Route Tool** and:

| Action | What it does |
|---|---|
| **RMB on an EasyNPC** | pick it for editing and open the route menu |
| **RMB on a block** | add a point to the picked NPC's route |
| **LMB on a block** | remove the nearest point |

The NPC starts walking as soon as its route has at least 2 points.

In the menu (RMB an NPC):

- **Mode** — loop / back & forth / once.
- **Point list** — each row has `−`/`+` pause, `Here` (place new points after it) and `Del`.
- **To end** — go back to appending points at the end.
- **Stop** — remove the route from the NPC.

> Walk speed comes from the NPC's own EasyNPC attributes, not from here.

## Building from source

```bash
./gradlew build
```

The jar lands in `build/libs/`.

You need the EasyNPC (Core) jar to compile — put it in `libs/` (named like `easy_npc-forge-1.20.1-6.24.0.jar`). It's not in the repo: it's someone else's mod, download it separately. It's used at compile time only (`compileOnly`) and is never bundled.

## Credits

- [MarkusBordihn](https://github.com/MarkusBordihn) — for EasyNPC, which this is built on.

## License

[MIT](LICENSE) © RS Studio
