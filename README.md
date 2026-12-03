# VillagerReroll Plugin

A Minecraft plugin for 1.16.5-26.3 that adds a reroll button to villager trading GUIs.
Compatible with Spigot, Paper, Purpur, and Folia servers.

## Features

- Adds a "Reroll Trades" button as the first trade in villager GUI
- Configurable emerald cost for rerolling
- Support for all villager professions (configurable)
- Folia-compatible scheduling system
- Customizable button appearance

## Installation

1. Download the latest `VillagerReroll-*.jar` from releases
2. Place it in your server's `plugins/` folder
3. Restart your server
4. Configure `plugins/VillagerReroll/config.yml` as needed

## Configuration

Default `config.yml`:
```yaml
# VillagerReroll configuration
enabled: true

# Cost in emeralds to reroll trades (0 = free)
reroll-cost: 1

# Whether to play sound effects
sounds: true

# Custom button item
button-material: ANVIL
button-name: "&e&lReroll Trades"
button-lore:
  - "&7Click to reroll villager trades"
  - "&7Cost: &a%cost% Emerald(s)"

# Which villager professions can be rerolled (empty = all)
allowed-professions:
  - LIBRARIAN
  - TOOLSMITH
  - ARMORER
  - WEAPONSMITH
```

## Permissions

- `villagerreroll.use` - Allows using the reroll button (default: true)
- `villagerreroll.admin` - Allows using `/villagerreroll reload` (default: op)

## Commands

- `/villagerreroll` or `/vr` - Shows plugin info
- `/villagerreroll reload` - Reloads configuration (requires villagerreroll.admin)

## How It Works

1. When a player opens a villager trading GUI, the plugin adds a special "Reroll Trades" trade as the first option
2. Clicking this trade consumes the configured emerald cost and generates new random trades for the villager
3. The new trades are based on the villager's profession and level
4. The reroll button remains as the first trade for subsequent interactions

## Building from Source

```bash
# Clone the repository
git clone https://github.com/yourusername/villager-reroll.git
cd villager-reroll

# Build with Gradle
./gradlew build

# The jar will be at build/libs/VillagerReroll-*.jar
```

## Development

The plugin uses a custom `Scheduler` class that works on both Folia and traditional Bukkit servers through reflection. All villager interactions are scheduled on the correct thread for Folia compatibility.

### Project Structure
```
src/main/java/com/example/villagerreroll/
├── VillagerReroll.java          # Main plugin class
├── command/MainCommand.java     # Command handler
├── listener/VillagerListener.java  # Event listeners
└── util/
    ├── Scheduler.java           # Folia/Bukkit compatible scheduler
    └── TradeReroll.java         # Core trade reroll logic
```

## License

MIT License

## Support

For issues or feature requests, please open an issue on GitHub.
"# villagereroll" 
