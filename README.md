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

**Known limit:** rerolls use the existing short, hand-written profession/level
trade lists in `util/TradeReroll.java`, not Minecraft's complete vanilla trade
tables. Some professions therefore produce the same offers on successive rerolls.
Rerolling replaces offers, including their previous uses; it does not reset the
villager's level or experience.

## Configuration

See [`src/main/resources/config.yml`](src/main/resources/config.yml) for defaults.

- `reroll-cost`: emeralds per action, default `1`; `0` (or negative) is free.
  Payment comes from the player inventory, not items already placed in trade inputs.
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
