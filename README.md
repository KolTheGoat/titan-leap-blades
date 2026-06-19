# Titan Leap Blades

Craftable Paper plugin that adds OP dual blades with leap movement and slam shockwaves.

## Features

- Craft two Titan Leap Blades with a shaped recipe.
- Right-click with a blade to leap forward.
- Land after leaping to cancel fall damage and trigger a damage shockwave.
- `/titanblades` gives a pair of blades to operators.
- Cooldowns and server-safe behavior are implemented in code.

## Crafting Recipe

```text
E D E
I N I
  S
```

- `E` = Ender Pearl
- `D` = Diamond
- `I` = Iron Ingot
- `N` = Netherite Scrap
- `S` = Stick

## Build

```bash
gradle build
```

The plugin jar will be in `build/libs/`.

## Install

1. Build the jar.
2. Copy `TitanLeapBlades-1.0.0.jar` into your Paper server's `plugins/` folder.
3. Restart the server.

## Notes

This is the first real implementation from the ModForge Market catalog. The website listing is a storefront entry; this repository contains the actual plugin source.
