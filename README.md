# ISIA (Iseeitall)
[![GitHub bug](https://img.shields.io/github/issues/ninjagoku4560/Iseeitall/bug?logo=github&logoColor=white&label=Bug%20Not%20Fix)
](https://github.com/ninjagoku4560/Iseeitall/issues) [![CurseForge Version](https://img.shields.io/curseforge/v/930301?logo=curseforge&logoColor=orange)](https://legacy.curseforge.com/minecraft/mc-mods/isia/files) [![Modrinth Version](https://img.shields.io/modrinth/v/iseeitall?logo=modrinth)](https://modrinth.com/mod/iseeitall/versions) [![GitHub Release Date](https://img.shields.io/github/release-date/ninjagoku4560/iseeitall?logo=github&logoColor=white&label=Last%20Update)](https://github.com/ninjagoku4560/Iseeitall/releases) [![I find a bug](https://img.shields.io/badge/Github-I_find_a_bug-red?logo=github)](https://github.com/ninjagoku4560/Iseeitall/issues/new)  [![I have an idea](https://img.shields.io/badge/Github-I_have_a_feature_idea-green?logo=github)](https://github.com/ninjagoku4560/Iseeitall/issues/new)

**It's a fabric server side logger mod**

## Required:
* [Fabric](https://fabricmc.net/)
* [Fabric API](https://modrinth.com/mod/fabric-api)
* Minecraft server

## History and lookup commands:
Every logged action is also saved in a SQLite database (`ISIAdata/history.db`), so you can search it in game.
All commands need OP level 2.

| Command | Description |
|---|---|
| `/isia lookup player <name> [time]` | Actions of a player (works for offline players too) |
| `/isia lookup radius <radius> [time]` | Actions around you (radius up to 100 blocks) |
| `/isia mining <radius> [time] [player]` | Who broke blocks around you, with the ores they found. Add a player to list the blocks they broke there |
| `/isia alerts [time]` | X-ray alerts (last 7 days by default) |
| `/isia inspect` | Toggle inspect mode: left-click a block to see its history instead of breaking it, right-click a face to see the history of the block in front of it (useful for mined blocks, which are now air) |
| `/isia page <n>` | Show another page of your last lookup |
| `/isia reload` | Reload the config file |

`time` limits the search to recent actions, for example `30m`, `2h`, `7d` or `1d12h` (`all` for no limit).
In the results, hover the time to see the exact date and click the coordinates to teleport there.

Only the actions enabled in the config are saved (and OPs only if `logIfOP=true`).
Broken blocks are always saved: `logWhenBreakBlock` only controls the console message.

### Example: who dug this suspicious tunnel?
1. Stand in the tunnel and run `/isia mining 30 7d`: you get each player who broke blocks around you, with how many and which ores.
2. Click a player name to list the blocks they broke there, with coordinates.
3. Or use `/isia inspect` and right-click the walls of the tunnel to see who broke each block.

## X-ray detection:
ISIA watches the rare ores players mine (diamond, ancient debris, emerald). Someone using X-ray digs straight from one vein to the next, so they find many veins while breaking very few blocks. When a player finds at least `xrayAlertVeins` veins within `xrayWindowMinutes` minutes, breaking at most `xrayMaxBlocksPerVein` blocks per vein, every online OP gets a message with **[Teleport]** and **[History]** buttons. The alert is also written to the console and saved in the history (`/isia alerts`), so it is not lost if no staff is online.

Ores next to each other count as one vein. Players in creative or spectator mode are ignored, and OPs too unless `logIfOP=true`. A player gets at most one alert every 10 minutes.

**An alert is a hint, not a proof**: a player exploring caves can find veins while breaking few blocks. Check with `/isia mining` and `/isia inspect` before taking action, and adjust the thresholds to your server.

## Config File:
You can find it in the config folder, his name is "ISIA.txt". <br>
Default Content:<br>
_logIfOP=false_ <br>
_logWhenBreakBlock=false <br>_
_logWhenHitEntity=true <br>_
_logWhenUseItem=true <br>_
_logWhenUseBlock=true <br>_
_logWhenUseEntity=true <br>_
_logIfStartSleeping=false <br>_
_logIfStopSleeping=false <br>_
_ExperimentalFeature=false <br>_
_saveHistory=true <br>_
_xrayDetection=true <br>_
_xrayWindowMinutes=30 <br>_
_xrayAlertVeins=4 <br>_
_xrayMaxBlocksPerVein=50 <br>_

The order of the lines does not matter. Missing options are added automatically with their default value.<br>
Use `/isia reload` (or `/reloadISIAConfig`) to apply changes without restarting the server.

### logIfOP: <br>
This setting is used to determine if the moderator will be log
### logWhenBreakBlock: <br>
This setting is used to determine whether you want to receive a message in the console, if a player breaks a block. Broken blocks are saved in the history in any case. <br>
### logWhenHitEntity: <br>
This setting is used to determine whether you want to receive a message in the console if a player hits an entity. <br>
### logWhenUseItem: <br>
This setting is used to determine whether you want to receive a message in the console if a player use an item. <br>
### logWhenUseBlock:
This setting is used to determine whether you want to receive a message in the console if a player use a block entity <br>
### logWhenUseEntity:
This setting is used to determine whether you want to receive a message in the console if a player use an entity like ride it
### logIfStartSleeping / logIfStopSleeping:
This setting is used to determine whether you want to receive a message in the console when a player starts / stops sleeping
### ExperimentalFeature:
Enables the steal detection (experimental): ISIA remembers the content of each container and who opened it last, and logs what that player took or put when the container is opened again. Data is stored in the "ISIAdata" folder.
### saveHistory:
Saves the logged actions in the history database used by the `/isia lookup` commands
### xrayDetection:
Enables the X-ray detection and the alerts to the staff
### xrayWindowMinutes:
Only the blocks broken during the last minutes are counted (number)
### xrayAlertVeins:
Number of rare ore veins needed to send an alert (number)
### xrayMaxBlocksPerVein:
An alert is sent only if the player broke this many blocks per vein or fewer (number). Raise it to detect more, lower it to get fewer false alerts
