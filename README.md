# AI Companion Mod for Minecraft 1.20.1 (Forge)

A sophisticated AI companion mod that adds a customizable NPC companion that follows you, fights with **Epic Fight** and **Punchy** mechanics, farms, mines, builds, and responds to commands.

## Features

### Core Features
- **Follow/Stay** - Companion follows you at configurable distance or stays at a position
- **Combat** - Attacks hostile mobs with vanilla, Epic Fight, or Punchy mechanics
- **Farming** - Automatically harvests and replants mature crops
- **Mining** - Mines ores automatically, crafts pickaxes when needed
- **Building** - Places structures from blueprints
- **Item Management** - Deposits items into nearby containers
- **Patrol/Guard** - Patrols area or guards a position
- **Self-Healing** - Eats food from inventory when injured
- **Auto-Equipment** - Equips best weapons, tools, and armor

### Compatibility
- **Epic Fight** - Uses combo system and custom attacks when detected
- **Punchy** - Compatible with Punchy combat mechanics
- **Curios** - Works with Curios inventory slots (optional)

## Installation

### For Players
1. Install **Minecraft Forge 1.20.1** (version 47.2.0+)
2. Install **Epic Fight** and **Punchy** mods (from your modpack)
3. Download the latest `ai-companion-mod-1.0.0.jar` from releases
4. Place in your `mods` folder
5. Launch Minecraft with Forge profile

### For Developers
```bash
# Clone and build
git clone <repo>
cd ai-companion-mod
./gradlew build

# Run client
./gradlew runClient

# Run server
./gradlew runServer
```

## Usage

### Spawning a Companion
1. **Creative Mode**: Use the "AI Companion Spawn Egg" from the creative tab
2. **Command Tool**: Craft/obtain the "Companion Command Tool" to manage companions

### Controlling Your Companion

#### Right-Click Interactions
- **Empty Hand + Sneak**: Opens inventory
- **Empty Hand (no sneak)**: Cycles through commands
- **Command Tool**: Opens full command GUI
- **Food**: Heals companion
- **Name Tag**: Renames companion

#### Commands (9 Total)
| Command | Description |
|---------|-------------|
| **Follow Me** | Follows you at configured distance |
| **Stay Here** | Stays at current position |
| **Attack Target** | Attacks entity you're looking at |
| **Farm Crops** | Finds and harvests mature crops |
| **Mine Ores** | Finds and mines nearby ores |
| **Build Structure** | Builds from blueprint at home position |
| **Deposit Items** | Puts items into nearby chests/barrels |
| **Patrol Area** | Patrols around home position |
| **Guard Area** | Stands guard, attacks nearby hostiles |

### Configuration
Config file: `config/aicompanion-common.toml`

Key settings:
- `followDistance` - Blocks to stay from owner (default: 3)
- `maxFollowDistance` - Teleport distance (default: 50)
- `autoAttack` - Auto-attack hostiles (default: true)
- `autoFarm` - Auto-farm crops (default: true)
- `autoMine` - Auto-mine ores (default: true)
- `useEpicFight` - Use Epic Fight mechanics (default: true)
- `usePunchy` - Use Punchy mechanics (default: true)
- `attackDamage` - Base damage (default: 8.0)
- `maxHealth` - Max health (default: 40)
- `inventorySize` - Inventory slots (default: 27)

## Epic Fight & Punchy Integration

The companion automatically detects these mods and uses their combat systems:

### Epic Fight
- Uses combo attacks (1-4 hit combos)
- Accesses Epic Fight capabilities for skills
- Animations sync with Epic Fight player models

### Punchy
- Uses Punchy's combo system
- Special move integration
- Compatible with Punchy Moves addon

## Building Blueprints

The companion can build structures from blueprints. Default includes a simple 5x5 house.
Custom blueprints can be added via datapacks or code.

## Commands (Operator)
```
/aicompanion spawn <player> - Spawn companion for player
/aicompanion heal <entity> - Heal companion
/aicompanion teleport <entity> <player> - Teleport companion to player
```

## Technical Details

### Architecture
- **Brain System**: Priority-based task queue
- **Tasks**: Modular AI tasks (Follow, Attack, Farm, Mine, etc.)
- **Networking**: Custom packets for command/sync
- **Inventory**: Forge ItemStackHandler capability
- **Rendering**: Humanoid model with armor/item layers

### Extending
Create custom tasks by implementing `AITask` interface:
```java
public class CustomTask implements AITask {
    // Implement required methods
}
```

Register in `CompanionBrain.registerDefaultTasks()`

## Troubleshooting

### Companion not spawning
- Ensure Forge 47.2.0+ is installed
- Check for mod conflicts in logs

### Epic Fight/Punchy not working
- Verify mods are loaded: `/modlist`
- Check config: `useEpicFight`/`usePunchy` enabled
- Look for errors in `logs/latest.log`

### Companion stuck
- Use "Stay Here" then "Follow Me" to reset pathfinding
- Increase `maxFollowDistance` in config

## License
MIT License - Feel free to use in modpacks

## Credits
- Epic Fight mod team for API reference
- Punchy mod team for compatibility
- Forge team for modding platform