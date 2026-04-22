# AdvancedBanDiscordBridge

Standalone Paper plugin that reads punishments from AdvancedBan and posts them to Discord using a webhook.

## Features

- Hooks into AdvancedBan's Bukkit event for live punishments
- Imports all existing punishments on startup through the AdvancedBan API
- Saves sent punishment fingerprints in `state.yml` so restarts do not repost old entries
- Uses Discord webhooks directly with no extra plugin dependency

## Build

```powershell
mvn package
```

Built jar:

```text
target/advancedban-discord-bridge-1.0.0.jar
```

## Setup

1. Put the jar in `plugins/`
2. Start the server once
3. Edit `plugins/AdvancedBanDiscordBridge/config.yml`
4. Set `webhook.url`
5. Restart or reload the server

## Notes

- This plugin depends on AdvancedBan.
- Startup sync uses AdvancedBan's `SELECT_ALL_PUNISHMENTS` and `SELECT_ALL_PUNISHMENTS_HISTORY` API queries.
