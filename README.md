# ISIA (I See It All)

[![GitHub issues](https://img.shields.io/github/issues/RX0kas/Iseeitall/bug?logo=github&logoColor=white&label=Open%20bugs)](https://github.com/RX0kas/Iseeitall/issues) [![Modrinth Version](https://img.shields.io/modrinth/v/iseeitall?logo=modrinth)](https://modrinth.com/mod/iseeitall/versions) [![CurseForge Version](https://img.shields.io/curseforge/v/930301?logo=curseforge&logoColor=orange)](https://legacy.curseforge.com/minecraft/mc-mods/isia/files) [![Report a bug](https://img.shields.io/badge/GitHub-Report_a_bug-red?logo=github)](https://github.com/RX0kas/Iseeitall/issues/new) [![Suggest a feature](https://img.shields.io/badge/GitHub-Suggest_a_feature-green?logo=github)](https://github.com/RX0kas/Iseeitall/issues/new)

**A server-side logger for Fabric that helps your staff find out who did what, where and when.**

Someone emptied a chest, dug a suspicious tunnel straight to the diamonds, or broke part of a build? ISIA records what players do and lets your moderators search it in game, in a few clicks. Players don't need to install anything.

## Features

### 🔎 Searchable history
Every logged action is saved with the player, the target, the position and the time. Search it in game:
- **by player**, even offline: `/isia lookup player Steve 2h`
- **by area** around you: `/isia lookup radius 10 1d`
- **block by block** with the inspector: `/isia inspect`, then left-click a block

Results are clickable: hover the time to see the exact date, click the coordinates to teleport there.

### ⛏️ Find who dug a tunnel
Found a strange mining tunnel? Stand in it and run `/isia mining 30 7d`:

```
----- ISIA: blocks broken within 30 blocks in the last 7d -----
Steve: 342 block(s), last 2h ago | ores: 12 deepslate_diamond_ore, 3 ancient_debris
Alex: 18 block(s), last 3d ago
```

Click a name to list every block that player broke there. With `/isia inspect`, **right-click** the walls of the tunnel to see who broke the block that used to be in front of them.

### 🚨 X-ray alerts
Someone using X-ray digs straight from one vein to the next: they find a lot of diamonds, ancient debris or emeralds while breaking very few blocks. ISIA notices it and warns every online OP:

```
[ISIA] Possible X-ray: Steve found 4 vein(s) (4 diamond) in 6m with only 53 block(s) broken (13 per vein) [Teleport] [History]
```

Alerts are also saved, so `/isia alerts` shows the ones you missed while no staff was online. Thresholds can be changed in the config.

> ⚠️ An alert is a hint, not a proof: a player exploring caves can also find ores while breaking few blocks. Check with `/isia mining` and `/isia inspect` before taking action.

### 📜 Console logs
Breaking blocks, hitting entities, using items, opening containers, interacting with entities, sleeping: choose what is written to the server console.

### 🧪 Steal detection (experimental)
ISIA remembers what each container holds and who opened it last. When it is opened again, it logs what the previous player took or put. Disabled by default.

## Installation

| | |
|---|---|
| Minecraft | 26.3 |
| Loader | [Fabric Loader](https://fabricmc.net/) 0.20.1 or newer |
| Dependency | [Fabric API](https://modrinth.com/mod/fabric-api) |
| Java | 25 or newer |
| Side | **Server only**: players join with an unmodded client |

Put the mod and Fabric API in the `mods` folder of your server and start it. The config file is created at `config/ISIA.txt`.

ISIA only runs on dedicated servers, not in singleplayer.

## Commands

All commands need OP level 2.

| Command | Description |
|---|---|
| `/isia lookup player <name> [time]` | Actions of a player (works for offline players) |
| `/isia lookup radius <radius> [time]` | Actions around you (radius up to 100) |
| `/isia mining <radius> [time] [player]` | Who broke blocks around you, with the ores they found. Add a player to list the blocks they broke there |
| `/isia alerts [time]` | X-ray alerts (last 7 days by default) |
| `/isia inspect` | Toggle inspect mode: **left-click** a block to see its history, **right-click** a face to see the history of the block in front of it (for blocks that were broken) |
| `/isia page <number>` | Another page of your last search |
| `/isia reload` | Reload the config file (also `/reloadISIAConfig`) |

`time` limits the search to recent actions: `30m`, `2h`, `7d`, `1w`, combined like `1d12h`, or `all`. Results are shown newest first, 10 per page.

## Configuration

`config/ISIA.txt`, with the default values:

```properties
logIfOP=false
logWhenBreakBlock=false
logWhenHitEntity=true
logWhenUseItem=true
logWhenUseBlock=true
logWhenUseEntity=true
logIfStartSleeping=false
logIfStopSleeping=false
ExperimentalFeature=false
saveHistory=true
xrayDetection=true
xrayWindowMinutes=30
xrayAlertVeins=4
xrayMaxBlocksPerVein=50
```

The order of the lines does not matter, and missing options are added back with their default value. Use `/isia reload` to apply changes without restarting.

| Option | Default | Description |
|---|---|---|
| `logIfOP` | `false` | Also log the actions of OPs (and check them for X-ray) |
| `logWhenBreakBlock` | `false` | Write broken blocks to the console. They are always saved in the history |
| `logWhenHitEntity` | `true` | Log when a player hits an entity |
| `logWhenUseItem` | `true` | Log when a player uses an item |
| `logWhenUseBlock` | `true` | Log when a player opens a container (chest, barrel, furnace, hopper...) |
| `logWhenUseEntity` | `true` | Log when a player interacts with an entity (ride, trade...) |
| `logIfStartSleeping` | `false` | Log when a player goes to bed |
| `logIfStopSleeping` | `false` | Log when a player wakes up |
| `ExperimentalFeature` | `false` | Enable the steal detection |
| `saveHistory` | `true` | Save the logged actions in the history used by the `/isia` commands |
| `xrayDetection` | `true` | Enable the X-ray alerts |
| `xrayWindowMinutes` | `30` | Only the blocks broken during this many minutes are counted |
| `xrayAlertVeins` | `4` | Number of rare ore veins needed for an alert |
| `xrayMaxBlocksPerVein` | `50` | Alert only if the player broke this many blocks per vein or fewer. Lower it if you get too many alerts |

An action that is disabled is neither written to the console nor saved in the history (except broken blocks, which are always saved).

## Stored data

Everything stays on your server, in the `ISIAdata` folder:
- `history.db`: SQLite database with, for each action, the player name and UUID, the action, the block, item or entity, the position and the time
- one file per container when the steal detection is enabled

ISIA does not store IP addresses or chat messages, and does not send anything over the network. The history is not cleaned up automatically yet: it grows with the activity of your server.

## Limits

- Only actions done by players are recorded: blocks destroyed by TNT, creepers or pistons are not.
- Actions are only known from the moment ISIA is installed.
- Mining is counted for X-ray alerts in memory: the count starts again when the server restarts.

## Thanks to
* [JetBrains](https://www.jetbrains.com/idea/) for the IDE
* [Eye icon by Freepik](https://www.flaticon.com/authors/freepik)
