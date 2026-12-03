# Movement Gear 1.1.0

Get around faster, climb higher, and plan your route. Three hand-held gadgets you craft yourself, plus a launch pad you build:

- **Grappling Hook**: aim at a cliff, a rock face or anything you built, up to 60 m away, and **click**. The hook flies out, bites and reels you in. Corner brackets around the crosshair show when something is within reach.
  - **Click** again to let go and keep your swing.
  - Press **Jump** while reeling to let go with a hop.
  - When you reach the anchor you hop up, so you land on ledges and roofs.
- **Glider**: while falling, hold **C** to glide where you look, sinking slowly (about 13 m/s forward, 2.5 m/s down). Hold **Shift** to dive faster. Let go of C, or touch the ground, to stop. Space stays your Jump and Jet Pack key, so you can fly up with the Jet Pack and glide down.
- **Rangefinder**: while you hold it, it shows the distance to what the crosshair points at (up to 1 km), how much higher or lower it is than your feet, and the distance across the ground, live. **Click** to mark a measurement on screen and in the chat. It also tells you whether the grappling hook can reach.
- **Jump Pad** (build menu, **Movement** tab): step on it to be launched into the air and forward in the direction the pad faces. Use it to switch power: **Low** (about 4.5 m high), **Medium** (about 9 m) or **High** (about 14.5 m). The power is saved with your world. Costs 1.5x a Platform.

Grapple onto a tower, switch to the Glider, and glide off it. Launch from a Jump Pad with the Glider in hand and glide on from the top.

## New in 1.1.0
- The Grappling Hook, Glider and Rangefinder are now real items with their own 3D models. Craft them, put them in your hotbar and hold the one you need.
- The glide key is now **C**, so gliding and the Jet Pack work together.
- The Rangefinder shows its readout as soon as you hold it, and can mark measurements.
- New sharp on-screen font for all readouts.

## Getting the gear
At an **Assembling Bench**, open **Recipes > Tools** (next to the Rock Deposit Scanner):

| Item | Unlocks with | Cost |
|---|---|---|
| Rangefinder | the Planet Analyser (early terraforming) | 1 Circuit Board, 1 Antenna, 1 Battery Cell |
| Glider | the Monitoring Screen | 3 Iron Beam, 1 Rotor, 1 Controller |
| Grappling Hook | the Rock Deposit Scanner | 1 Hydraulic Piston, 2 Iron Beam, 1 Controller |

Put the item in your hotbar and select it. Each gadget only works while it is in your hand.

## Keys
| | Default |
|---|---|
| Use the item in your hand | Left click |
| Grappling Hook: fire / let go | Left click or **G** |
| Grappling Hook: let go with a hop | Jump |
| Glider: glide / dive | hold **C** while falling / hold **Shift** |
| Rangefinder: mark a measurement | Left click or **N** |

## Requirements
- EdenMods with **Eden Mod Loader 0.9.6** or newer (the mod needs loader API 3 / 0.8.0+; 0.9.6 is the current loader).
- Singleplayer.

## Install
This repository is the source. Built release zips can be added on GitHub later.

1. Close the game.
2. After building (see below), copy the built mod folder into `C:\EdenMods\mods\` for the regular 1.11 game, so you have `C:\EdenMods\mods\movement-gear\mod.json`. Replace an older folder of the same name.
3. There is no separate 1.11d beta build of this mod.
4. Start the game with EdenModLoader **0.9.6 or newer** and press F8 to confirm the mod is listed and on.

## Build
You need JDK 17+, a local copy of the game jar (not included, do not add it to this repository) and `EdenModLoader.jar` 0.9.6+. See `build.sh`.

## Settings
Edit `movement.properties` in the mod folder, then type `/movement reload` in the chat. You can change:
- the keys
- grapple reach and pull speed
- glide and dive speeds
- the jump pad powers
- the rangefinder reach

You can also switch single gadgets off. `/movement` shows how to use each one.

## Notes
- The gear does nothing while you drive or sit in a vehicle, fly in free flight, or swim.
- While Photo Mode's free camera is active, the gear stays out of the way.
- Switch the mod off in the F8 menu at any time. Placed Jump Pads and crafted gear stay in your world but do nothing until you switch the mod on again.
- Uninstall: first remove your Jump Pads in game (to get the materials back) and drop or use up your gear, then delete the `movement-gear` folder.

Unofficial community project for Eden Crafters. Not affiliated with, endorsed by or supported by Osaris Games.
