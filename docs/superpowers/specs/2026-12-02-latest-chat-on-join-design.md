# Latest chat on every join

Supersedes the per-player missed-chat behavior. On every join, including the first or an immediate reconnect, replay the shared window of up to 30 latest public player-chat and public system lines, oldest first, with `[Lịch sử]`. Do not track when the player left or whether they already saw a line. If nothing is eligible, send nothing. Keep Fabric Minecraft 26.3 offline-mode support without client installation. Preserve existing capture, sender identity, chat visibility/filtering and per-line audience exclusions (including the recipient's own join/leave announcements). Continue to ignore the pre-feature `message-buffer.dat`.

## Approaches

Replace the old mode outright, as approved: make replay a read-only snapshot of the shared window, and remove the disconnect tracking. A two-mode config would retain unused state and complexity. Read existing `missed-chat.dat` version 2 and preserve its lines while ignoring the old cutoff records. Use a version 3 snapshot containing only ordered entries; upgrade on the next successful append, with atomic replacement and no write on join. A crash no longer requires invalidating replay because there are no individual cutoffs.
