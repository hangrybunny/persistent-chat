# Persistent Chat

On Minecraft 26.3 Fabric servers, Persistent Chat automatically shows the latest 30 public chat lines and public server announcements on every join, including the first join and immediate reconnects. The limit is shared; lines are shown oldest first with a `[Lịch sử dd/MM HH:mm:ss]` prefix giving the time the line was recorded in GMT+7. If the line already starts with a `[HH:mm:ss]` time (for example from a Styled Chat format), only the date is added: `[Lịch sử dd/MM] [HH:mm:ss] ...`. Lines saved by earlier versions have no recorded time and show `[Lịch sử]`. No client mod is required. Previously seen lines may appear again; if there are no eligible lines, nothing is sent.

## Build and install (Minecraft 26.3)

With Eclipse Temurin JDK 25:

```sh
bash ./gradlew --no-configuration-cache --configure-on-demand :26.3:test :26.3:buildAndCollect
```

Replace the previous Persistent Chat JAR in the server's `mods/` directory with `build/libs/2.1.0/persistent-chat-2.1.0+26.3-fabric.jar` (not the `-sources.jar`). For a Docker bind mount `./server:/data`, use `./server/mods/`. Keep Fabric Loader 0.19.5 or newer and Fabric API. Cloth Config and Mod Menu are not needed on the dedicated server. Keep the optional client mod and its dependencies only if you want local chat persistence.

Public announcements include server-wide, non-overlay messages and the console's `/say`; join/leave notices are replayed to everyone, including the player they concern (the notice for the join in progress is not repeated, since it is shown live). Private commands, whispers, team chat, staff-only messages and replay output are not recorded by the replay hooks. Player-authored chat is replayed unsigned on offline-mode servers only, with the original sender UUID so vanilla can apply its chat and social settings. The server also omits player chat for clients that request system-only chat or text filtering. Styled Chat 2.14.0+26.3 is supported using the text it broadcasts; with an unrecognized Styled Chat version, formatted player chat is skipped instead of storing raw input.

The world-scoped `.persistent-chat/missed-chat.dat` file is separate from the old `message-buffer.dat` (never imported). Existing saved public lines are preserved on upgrade; the old per-player disconnect markers are ignored. The store is updated when a public line is recorded, not when a player reads history. An unreadable or unwritable history file disables history for that server session. Offline-mode player names/UUIDs are not authenticated; do not use replay as a private messaging system.

## Optional: send live public chat as system messages

On a trusted offline-mode server, set the JVM option `-Dpersistent-chat.live-chat-as-system=true` (disabled by default). With itzg Docker Compose, append it to `JVM_OPTS` rather than replacing any existing options:

```yaml
environment:
  JVM_OPTS: "-Dpersistent-chat.live-chat-as-system=true"
```

This changes unsigned, unfiltered live public player chat only. It preserves Styled Chat formatting and the server's recipient checks; whispers, team chat, commands, and history replay keep their original delivery. Minecraft may label the line as a system message rather than player chat. These lines are no longer reportable as player chat and may bypass the recipient’s secure-only, block, and friends-only settings; do not enable this without informing players. On Minecraft 26.3, system messages containing `<Name>` can still trigger a name-based blocklist check; use a Styled Chat public `chat` format such as `<gray>[%server:time_new zone:Asia/Ho_Chi_Minh%]</gray> ${player}: ${message}` if that check is the suspected cause. Even then, no FPS improvement is guaranteed, and history replay still uses player chat for player-authored lines.

## Optional: automatic name colors

Persistent Chat registers the Placeholder API placeholder `%persistentchat:colored_name%`. It shows the player's account name in a color picked from a fixed palette of 12 bright colors, using a stable hash of the exact name: the same name always gets the same color, across restarts and servers, with no commands and nothing stored. New players get a color automatically. Clicking the name suggests `/tell <name> `, and hovering over it shows the player, as with vanilla names.

Placeholder API is bundled with Styled Chat; if it is not installed, the placeholder simply does not exist and the rest of the mod works as before. To use it, replace `${player}` in the `chat` format of `config/styled-chat.json`, for example:

```json
"chat": "%persistentchat:colored_name% <dark_gray>»</dark_gray> ${message}"
```

Then run `/styledchat reload` or restart the server. The color depends only on the account name, so renaming an account may change its color, and two players can share a color. The placeholder replaces `${player}`, so any Styled Chat `display_name` customisation or rank prefix no longer appears in chat lines using this format. History replay sends saved lines as plain text, so replayed lines are not colored.

### Smoke test

Send a public announcement from the server console. Join with a client that does not have Persistent Chat and has never joined before: it should see the announcement in history. Rejoin immediately: the announcement should appear again. Repeat across a clean restart.
