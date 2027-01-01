# Changelog

All releases of Create: Train Parts, newest first. Versions for Minecraft 1.21.1 run on NeoForge and versions for 1.20.1 run on Forge. A change that applies to only one of them is marked **(1.21.1)** or **(1.20.1)**.

| Version | Released | Minecraft | Create |
|---|---|---|---|
| [0.8.0](#080) | unreleased | 1.21.1, 1.20.1 | 6.0.10, 6.0.8 |
| [0.7.1](#071) | 2026-12-17 | 1.21.1, 1.20.1 | 6.0.10, 6.0.8 |
| [0.7.0](#070) | 2026-12-16 | 1.21.1, 1.20.1 | 6.0.10, 6.0.8 |
| [0.6.1](#061) | 2026-11-23 | 1.21.1, 1.20.1 | 6.0.10, 6.0.8 |
| [0.6.0](#060) | 2026-11-13 | 1.21.1, 1.20.1 | 6.0.10, 6.0.8 |
| [0.5.2](#052) | 2026-07-21 | 1.21.1, 1.20.1 | 6.0.10, 6.0.8 |
| [0.5.1](#051) | 2026-07-19 | 1.21.1, 1.20.1 | 6.0.10, 6.0.8 |
| [0.5.0](#050) | 2026-07-17 | 1.21.1, 1.20.1 | 6.0.10, 6.0.8 |
| [0.4.1](#041) | 2026-07-08 | 1.21.1 | 6.0.9 |
| [0.4.0](#040) | 2026-05-07 | 1.21.1, 1.20.1 | 6.0.9, 6.0.8 |
| [0.3.6](#036) | 2026-02-02 | 1.21.1 | 6.0.9 |
| [0.3.5](#035) | 2026-01-26 | 1.21.1 | 6.0.9 |
| [0.3.4](#034) | 2026-01-25 | 1.21.1 | 6.0.9 |
| [0.3.3](#033) | 2026-01-24 | 1.21.1 | 6.0.9, 6.0.8 |
| [0.3.2](#032) | 2025-09-13 | 1.21.1 | 6.0.4, later 6.0.7 and 6.0.8 |
| [0.3.1](#031) | 2025-09-09 | 1.21.1 | 6.0.4 |
| [0.3.0](#030) | 2025-09-08 | 1.21.1 | 6.0.4 |
| [0.2.0](#020) | 2025-08-08 | 1.21.1 | 6.0.4 |
| [0.1.1 – 0.1.3](#013) | 2025-07-20 – 2025-07-27 | 1.21.1 | 6.0.4 |
| [0.0.1](#001) | 2025-06-25 | 1.21.1 | 6.0.4 |

## 0.8.0

*Not released yet. Requires Create 6.0.10 on 1.21.1, or Create 6.0.8 on 1.20.1.*

### New
- **Turntable Bearing:** turns the straight track on top of it, with any train standing on it, by quarter turns, or by eighth turns onto diagonal track. Right-click it with an empty hand to make it active. Blocks glued to it turn along, and a Sequenced Gearshift sets the angle. Comes with a recipe and two ponders.
- Copycat sliding doors and copycat folding doors.
- Click a pantograph with a wrench to widen its head to two blocks: it stands higher and reaches a wire further to the side.
- Placement guide for sliding windows: hold a window while looking at one of the same kind to place the next one beside it.
- Ctrl now also selects groups of copycat steps and windows, and highlights the train steps a mode change applies to.
- Train parts sound like their material, and steps, slides, windows and hatches make a sound when they start to open.
- The creative tab is grouped under three banners: Track & Trackside, In & On the Train, and Electrification.
- Translations: every string is now translated into Simplified Chinese, Japanese and Russian. Brazilian Portuguese, German, Spanish, French, Korean, Traditional Chinese and Dutch are new.

### Compatibility (1.21.1)
- **Create: Electro Energetics:** a train assembled as electric with its pantographs also runs under that mod's wires.
- **Sable physics trains, such as Loconautics':** bellows between them have collision, and the Turntable Bearing can turn them.
- **Loconautics:** the train speedometer shows while driving from an Analog Controller.

### Fixes
- **(1.20.1)** Fixed the crash on load, `BogeyStyle cannot be cast to BogeyStyleAccessor`, that 0.7.0 and 0.7.1 had on Forge (#60, #61). The mod's mixins now load on Forge.
- Trains with bellows no longer fail to disassemble and drop their blocks.
- Carriages behind bellows can go through portals again.
- Jacobs bogie frames stay in place on a turning turntable.
- A carriage standing on a single Jacobs bogie can no longer be assembled with a carriage behind it, which would have been joined without a visible coupling.
- The modern catenary connector's brace on girders shows the girder texture instead of a black box.
- The crossing arm placement guide no longer places extenders on the far side of the crossing.
- Wrenched train steps and slides reconnect right away, window joins redraw after a mode change, and the wrench highlight is hidden on open parts.
- The mod no longer writes to the log.

## 0.7.1

*2026-12-17. Requires Create 6.0.10 on 1.21.1, or Create 6.0.8 on 1.20.1.*

### New
- **Sliding hatches** for roofs and ceilings, in glass, andesite, brass, copper, train and copycat. Place one on the top or bottom half of a block, and it slides away from you when it opens. Click it, or power it with redstone, to open it. Hatches next to each other open and close together.

### Compatibility
- **Create: Power Grid:** its Device Connector can be placed on catenary generators and connectors to feed them FE, which powers the wire.
- **Modern Train Parts** and **Create: Pantographs & Wires:** our pantographs run trains under their wires, and their pantographs work on ours.
- **Other mods' pantographs on our wires** (Modern Train Parts, Pantographs & Wires, and on 1.21.1 Electro Energetics) count for Assemble Electric Train, power the train under a live wire and put its load on the wire's generators.
- **(1.21.1)** **Create: Electro Energetics:** its Converter can feed FE into catenary generators.
- **(1.21.1)** **Loconautics and other Sable-based mods:**
  - On a Sable train, a pantograph rises to a live wire and passes its energy as FE to the blocks beside it, for example to an electric motor. A new server config setting sets how much.
  - Two carriages with Jacobs bogies facing each other join into one bogie, with the shared frame drawn between them, and still take curves freely (#49).
  - The Assemble Electric Train button no longer covers Loconautics' own assembly button.

### Fixes
- Bellows now render with shader packs such as Photon (#57).

### Known issue
- **(1.20.1)** The game crashes on load with `BogeyStyle cannot be cast to BogeyStyleAccessor` (#60, #61). Fixed in 0.8.0.

## 0.7.0

*2026-12-16. Requires Create 6.0.10 on 1.21.1, or Create 6.0.8 on 1.20.1.*

### Electric trains
- **Overhead wires:** hang Catenary Wire between catenary connectors. A catenary has a sagging messenger wire, a straight contact wire and droppers.
- **Catenary generator:** turn it with a shaft and it powers every connector wired to it, at 16 RPM or more and without overstress. Its voltage follows its speed, so slower generators make slower trains. Trains put stress on the generators feeding their wire, more while accelerating than while cruising.
- **Power Cable** links generators and connectors without hanging a catenary.
- **Catenary connectors,** modern and wooden, mount on the face of the block you click: as a brace on girders, or as a hook under beams, which you can toggle by clicking it.
- **Wooden girder,** which works like Create's metal girder.
- **Pantographs,** modern and wooden. On a carriage roof, one rises to a wire up to about two blocks above it, powers the train and throws sparks.
- A train under a live wire runs as if fuelled. **Assemble Electric Train** on the station screen builds a train that burns no coal, makes no steam and can't drive away from a live wire.
- Click both ends of a wire with a Wrench to take it down.
- Generators and connectors store and pass FE. Create Crafts & Additions' wires attach to them.

### Train accumulators
- Accumulators store FE and stack into one tank, with a charge bar and comparator output.
- On a train they pool into one battery: it charges under a live wire, drives the train at lower speeds away from it, and recovers some energy when the train rolls to a stop.
- A catenary connector on a placed accumulator makes it a buffer for the wire.
- New server config settings cover capacity, charge rate, speeds, drain and regenerative braking.

### Speedometer
- Drivers wearing goggles see a round dial beside the hotbar with the train's speed in km/h, whether it runs on coal or electricity, and the accumulator charge. It can be turned off in the new client config, and the mod now has a config screen.

### Jacobs bogies
- Two carriages can share one bogie: cycle a bogey to the Jacobs bogey and put the next carriage's Jacobs bogey one or two blocks away. The shared frame follows the coupling on curves, and a two-block gap adds a third wheelset.
- Frame textures are adapted from Steam 'n' Rails (LGPL-3.0).

### Copycat train parts
- A copycat train step, train slide and sliding window, cut from a zinc ingot in a stonecutter. Right-click a closed part with a full block to copy it, click again to rotate it, and sneak-wrench to take the block off.

### Ponders
- New scenes for the overhead wire, the pantograph, electric trains, accumulators and accumulators on a train, and a Jacobs bogie scene on the Train Station.

### Changes
- Train steps and slides work as a row: clicking or redstone opens or closes the whole row.
- **(1.21.1)** Bellows connect on trains made with Sable-based mods such as Loconautics.
- The creative tab is sorted by feature.

### Fixes
- Fixed a startup crash with mods that change Create's value scroll display, such as Santa Logistics.
- Fixed a crash in large modpacks where partial models were missing when bellows were drawn.
- Bellows no longer connect across two carriages after one is removed.
- Fixed heavy server load from open steps and slides near entities (#53).
- Long crossing arms no longer disappear before they leave the screen.

### Known issue
- **(1.20.1)** The game crashes on load with `BogeyStyle cannot be cast to BogeyStyleAccessor` (#61). Fixed in 0.8.0.

## 0.6.1

*2026-11-23*

### Fixes
- Bellows on slopes.
- Side collisions.
- Stairs tags.
- Bellows rendering in the distance.
- Disassembly breaking trains.

## 0.6.0

*2026-11-13*

### New
- **Bellows** to connect train carriages, in five sizes: 1×2, 2×2, 2×3, 3×2 and 3×3. They bend with the gap between the carriages, have collision that follows their curved shape, and are crafted from Create belt connectors. A placement arrow helps line them up.
- A ponder scene on connecting bellows.

### Changes
- Better collision for crossing barriers and bells, and barrier mode changes now reach connected arms, also on contraptions.
- Fewer generated model files, with model variants handled at runtime.

### Fixes
- Bellow collision jitter, alignment on angled connections, frame collision and rendering on contraptions.

## 0.5.2

*2026-07-21*

### Fixes
- Added the missing Pole recipe.

## 0.5.1

*2026-07-19*

### Fixes
- Fixed the crossing sound and a glitch with Create's sounds.
- **(1.20.1)** Fixed the required Java version.

## 0.5.0

*2026-07-17. Requires Create 6.0.10 on 1.21.1, or Create 6.0.8 on 1.20.1.*

### New
- **Crossing bells** with their own sound. Click a crossing with a bell to add one; it rings only while the gate is closing, and drops when the crossing is broken.
- **Colourable crossing arms:** click an arm with a dye, or hold Ctrl to dye all connected arms. New arm extenders copy the colour next to them.
- **Pole** block for building crossings, and arm extenders can be placed straight onto crossings.
- Connected crossing variants, and crossings start open or closed to match the shaft turning them.
- Tooltips, and ponders for crossing bells and arm colours.

### Fixes
- Bells ringing while the gate stood still.
- Arm extender placement and connections, and removing arms.

## 0.4.1

*2026-07-08. 1.21.1 only, Create 6.0.9.*

### New
- **Barrier mode** for crossings: set with a wrench, it stops players from jumping over the closed gate.

## 0.4.0

*2026-05-07. Requires Create 6.0.9 on 1.21.1, or Create 6.0.8 on 1.20.1.*

### New
- **Minecraft 1.20.1 (Forge)** version.
- Russian, Japanese and Chinese translations, contributed by MaxKuz67, Anpan715 and jim139129.

### Fixes
- Fixed seeing through the world behind sliding windows.

## 0.3.6

*2026-02-02*

- Changed the creative tab icon.
- Fixed the crossing ponder.

## 0.3.5

*2026-01-26*

### Fixes
- Sliding window collision.
- The mode selector's text.

## 0.3.4

*2026-01-25*

### Fixes
- Windows' collision didn't move when assembled on a train (#17).
- Errors in the log with Create 6.0.8 (#18).
- Multiplayer servers failing to start (#20).
- A crash with Create: Dragons Plus installed (#21).

## 0.3.3

*2026-01-24*

- Updated to Create 6.0.9, with a separate build for Create 6.0.8.

## 0.3.2

*2025-09-13*

- New logo.
- Changed the speed of the crossing gate.
- Builds for Create 6.0.7 and 6.0.8 followed on 2025-11-04.

## 0.3.1

*2025-09-09. On CurseForge only.*

### Fixes
- Blocks turning dark when they close.

## 0.3.0

*2025-09-08*

### New
- **Crossing gates** and **arm extenders,** with ponder scenes for crossings and level crossings.

### Fixes
- Lighting on slides and steps.
- A ponder crash with Create's fluid tanks, contributed by MarbleGateKeeper.

## 0.2.0

*2025-08-08*

- The mod's blocks can now be mined, with an axe or a pickaxe, and drop themselves.
- Train parts can be turned with a wrench.

## 0.1.3

*0.1.1 on 2025-07-20, 0.1.2 on 2025-07-22 and 0.1.3 on 2025-07-27. 0.1.1 and 0.1.2 are on Modrinth only.*

### New
- **Sliding windows,** which open in the direction of their mode.
- The first ponder scenes, and recipes.

## 0.0.1

*2025-06-25. Beta.*

- First version, with **train steps** and **train slides** in several materials. Connected steps open and close together.
