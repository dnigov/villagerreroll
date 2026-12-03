# VillagerReroll

A villager trade reroll button **inside the real vanilla merchant screen**.
Built against Spigot 1.16.5, with Java 8 bytecode and reflective Folia scheduling.
Intended for Spigot, Paper, Purpur and Folia 1.16.5+ (Folia where available);
this is not a claim that every server/version combination has been tested.

## How to use

1. Put `build/libs/VillagerReroll-1.0.0.jar` in your server's `plugins/` folder and restart.
2. Right-click an adult villager normally: no sneaking and no separate chest menu.
3. **Click the first trade row, “Reroll Trades”**, to pay the configured emerald
   cost from your player inventory and regenerate the villager's offers.
   The screen briefly reopens to send the updated offers to the client.
4. Select any other row to trade normally.

Vanilla has no spare button slot. The first row is a deliberately exhausted,
non-purchasable action row, so it may show a red out-of-stock cross; you select
the row itself, not buy its output. No button item can be collected.
The row is removed on close, and marked leftovers from a crash/reload are
stripped on the next open. Real trades and their uses are preserved on close.

## Where the new offers come from

Rerolls use **the running server's vanilla trade generator**, not a plugin-owned
trade table. Each unlocked level is generated separately, from novice up to the
villager's current level, then the offers are combined. This preserves the
server's own item pools, prices, enchantments and any enabled trade experiments.
The villager keeps its profession, biome type, level and experience.
Rerolling replaces offers and resets their uses; it does not reset those stats.

The plugin temporarily changes the profession to invalidate vanilla's cached
offers and reads fresh recipes at each level. It restores the original state
and offers before payment; only a successful paid action installs the new set.
This uses the 1.16.5 Bukkit API and does not need newer Paper-only methods or
version-specific NMS reflection. A changed row order alone does not count as a
new set: identical offers are retried up to eight times. If no different set is
found, the player is told and **is not charged**.
Some vanilla profession/level pools are inherently fixed (for example novice
clerics, cartographers and masons); different offers at those levels may not
exist. The plugin will not invent non-vanilla offers or increase their level.

CraftBukkit-based Spigot, Paper, Purpur and Folia use this vanilla path when the
capability check succeeds. An unsupported implementation logs one warning at
enable and uses `util/LegacyTrades.java`, the old limited lists. If a later
generation attempt fails its rollback-protected runtime check, it logs one
warning then uses that fallback until restart. The fallback is deliberately
limited and may repeat offers; check the startup `Trade source:`/warning log.
Unemployed villagers and nitwits have no vanilla trades; keep
`require-profession: true` (the default).

## Configuration

See [`src/main/resources/config.yml`](src/main/resources/config.yml) for defaults.

- `reroll-cost`: emeralds per action, default `1`; `0` (or negative) is free.
  Trade inputs (including legacy-server auto-filled emeralds) are returned to
  available player-inventory space first, then payment comes from that inventory.
- `cooldown-seconds`: per-player reroll cooldown, default `0`.
- `sounds`: play the success sound, default `true`.
- `require-profession`: exclude unemployed villagers/nitwits, default `true`.
- `button-material`, `button-custom-model-data`, `button-name`, `button-lore`:
  appearance; `%cost%` in lore is replaced with the cost.
- `resource-pack.enabled`, `.url`, `.sha1`: optionally send a hosted pack on join.

**Migration:** `gui.*` and `require-sneak` are no longer used. Remove those keys
from existing configs; `/vr reload` reloads supported settings.

### Resource pack

The button defaults to **paper with CustomModelData `10001`**. The bundled
[`resourcepack/`](resourcepack/) supplies its texture; without the pack it is paper.
Build with `./gradlew build` to create `build/resourcepack/VillagerReroll-Pack.zip`
and print its SHA-1. Host that zip yourself and set the resource-pack URL and hash.
Minecraft changes pack formats/model definitions across versions, so validate the
bundled pack on your target client version separately.

## Permissions and commands

- `villagerreroll.use`: use the action row (default: everyone). Without it the
  villager opens with ordinary vanilla trades only.
- `villagerreroll.admin`: `/villagerreroll reload` (default: operators).
- `/villagerreroll` or `/vr`: plugin info.

## Build and test

```sh
./gradlew --no-daemon build
```

Use JDK 21 for the Gradle build; the plugin itself targets Java 8 bytecode.
The build runs the JUnit regression suite and packages both the jar and resource
pack. The tests mock the 1.16.5 API; they are not a substitute for in-game checks.

Folia API calls stay behind reflection in `util/Scheduler.java`. Inventory event
handlers run on the owning thread, and rerolls are deferred to the player's
entity scheduler; if the villager has moved to a different region, no payment
or mutation is attempted.
