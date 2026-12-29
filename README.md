# Chat

<!-- BentoBox stats badges: https://download.bentobox.world/admin (Badges tab) -->
[![Servers](https://download.bentobox.world/badge/Chat/servers.svg)](https://download.bentobox.world/) [![Downloads](https://download.bentobox.world/badge/Chat/downloads.svg)](https://download.bentobox.world/) [![Minecraft](https://download.bentobox.world/badge/Chat/mc.svg)](https://download.bentobox.world/)

This addon gives players Team Chat and Island Chat for any BentoBox gamemode.

## Island chat

When enabled, chat is limited to just players on the island, including visitors. Admins or mods can listen into island chats using a spy command.

## Team chat

When enabled, chats will go only to team members. Team players can toggle whether their chat will go onto the team chat channel or not. Admins can listen into all team chats using a spy command.

## Commands
### Player commands

* `chat` - toggles island chat on and off
* `teamchat` - toggles whether player's chat goes to the team channel or not

### Admin commands

* `chatspy` - toggles island chat on and off
* `teamchatspy` - toggles whether player's chat goes to the team channel or not

The config also has settings to log all chats if required.

## Placeholders

These need PlaceholderAPI. Replace `[gamemode]` with the game mode's name in lower case, e.g. `bskyblock`.

* `%[gamemode]_chat_team_on%` - whether the player has team chat on
* `%[gamemode]_chat_island_on%` - whether the player has island chat on for the island they are standing on

Team chat is a single toggle shared by all game modes, so `%[gamemode]_chat_team_on%` shows `On` for every game mode where the player is in a team.

They show `On` or `Off` in the player's language. The text can be changed in the locale files.

## Configuration

```
# Configuration file for Chat
team-chat:
  gamemodes:
  - BSkyBlock
  - AcidIsland
  - CaveBlock
  - SkyGrid
  # Log team chats to console.
  log: false
island-chat:
  # Lists the gamemodes in which you want the Chat addon to be effective.
  gamemodes:
  - BSkyBlock
  - AcidIsland
  - CaveBlock
  - SkyGrid
  # Log island chats to console.
  log: false
```

## Permissions

```
permissions:
  bskyblock.chat.team-chat:
    description: Player can use team chat
    default: true
  bskyblock.chat.island-chat:
    description: Player can create a welcome warp sign
    default: true
  bskyblock.chat.spy:
    description: Player can use team or island chat spy
    default: op
 
  acidisland.chat.team-chat:
    description: Player can use team chat
    default: true
  acidisland.chat.island-chat:
    description: Player can create a welcome warp sign
    default: true
  acidisland.chat.spy:
    description: Player can use team or island chat spy
    default: op

  caveblock.chat.team-chat:
    description: Player can use team chat
    default: true
  caveblock.chat.island-chat:
    description: Player can create a welcome warp sign
    default: true
  caveblock.chat.spy:
    description: Player can use team or island chat spy
    default: op

  skygrid.chat.team-chat:
    description: Player can use team chat
    default: true
  skygrid.chat.island-chat:
    description: Player can create a welcome warp sign
    default: true
  skygrid.chat.spy:
    description: Player can use team or island chat spy
    default: op
 
```

## Like this addon?
You can [sponsor](https://github.com/sponsors/tastybento) to get more addons like this and make this one better!

