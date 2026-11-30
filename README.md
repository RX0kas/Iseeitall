# ISIA (Iseeitall)
[![GitHub bug](https://img.shields.io/github/issues/ninjagoku4560/Iseeitall/bug?logo=github&logoColor=white&label=Bug%20Not%20Fix)
](https://github.com/ninjagoku4560/Iseeitall/issues) [![CurseForge Version](https://img.shields.io/curseforge/v/930301?logo=curseforge&logoColor=orange)](https://legacy.curseforge.com/minecraft/mc-mods/isia/files) [![Modrinth Version](https://img.shields.io/modrinth/v/iseeitall?logo=modrinth)](https://modrinth.com/mod/iseeitall/versions) [![GitHub Release Date](https://img.shields.io/github/release-date/ninjagoku4560/iseeitall?logo=github&logoColor=white&label=Last%20Update)](https://github.com/ninjagoku4560/Iseeitall/releases) [![I find a bug](https://img.shields.io/badge/Github-I_find_a_bug-red?logo=github)](https://github.com/ninjagoku4560/Iseeitall/issues/new)  [![I have an idea](https://img.shields.io/badge/Github-I_have_a_feature_idea-green?logo=github)](https://github.com/ninjagoku4560/Iseeitall/issues/new)

**It's a fabric server side logger mod**

## Required:
* [Fabric](https://fabricmc.net/)
* [Fabric API](https://modrinth.com/mod/fabric-api)
* Minecraft server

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

The order of the lines does not matter. Missing options are added automatically with their default value.<br>
Use `/reloadISIAConfig` (OP level 2) to apply changes without restarting the server.

### logIfOP: <br>
This setting is used to determine if the moderator will be log
### logWhenBreakBlock: <br>
This setting is used to determine whether you want to receive a message in the console, if a player breaks a block. <br>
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
