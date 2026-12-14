# GTNH Nihilo

<p align="center"><img src="docs/images/logo.png" width="160" alt="GTNH Nihilo"></p>

<p align="center"><b><a href="https://www.curseforge.com/minecraft/mc-mods/gtnh-nihilo">Download on CurseForge</a></b></p>

GT New Horizons from nothing. GTNH Nihilo turns GT New Horizons into a void skyblock: you start on one tree and
one dirt block, and every material in the pack stays reachable, all the way to the Stargate, without breaking GTNH's
tier gates.

The mod adds content and recipes only. It reuses what GTNH already has wherever it can: sieves give GregTech's own raw
ores, pebbling gives GT stone dust, and the hand tools are GT's tools. Machine parts come from GT machines of the right
voltage. Every feature can be switched off.

Requires GT New Horizons 2.9.2. Minecraft 1.7.10, Forge 10.13.4.1614. The file name carries the GTNH version a build is
for (`gtnhnihilo-2.9.2-1.0.0.jar`); builds follow GTNH's updates.

![A starting island with sluices, barrels and crucibles](docs/images/island.png)

## What's in it

**Void world.** Pick the **GTNH Nihilo** world type on the Create New World screen (on a server:
`level-type=gtnhnihilo` in `server.properties`) and every dimension of that world, including the Nether, the End, the
Twilight Forest and the planets, generates empty. Worlds of any other type keep their terrain.
Biomes, mob spawn lists and dimension names stay, so void miners, underground fluids, bees and crops keep working. A
small spawn island; arrival platforms in void dimensions. Falling into the void kills you as usual, except on
Peaceful, where it puts you back on the last solid ground with your items (configurable). Any respawn in a void world
gives at least half a hunger bar. TConstruct's floating slime islands still generate, as rarely as in a normal world. Entering the void Nether tells you where the nearest fortress lies (its blazes and wither skeletons
still spawn there). Space stations and Amun-Ra motherships keep their own generator, so they still get their starter
base.

**Ocean world.** The **GTNH Nihilo Ocean** world type (`level-type=gtnhnihilo_ocean`) is the same, except the Overworld
is one endless ocean: ocean biome everywhere, water from the surface (y 63, configurable) down to a bedrock floor, and
the same starting tree on a dirt block at the surface. The other dimensions get seas of their own on a bedrock floor:
lava in the Nether (up to y 31), Hardcore Ender Expansion's Ender Goo in the End (y 30), water in the Twilight Forest and
any other dimension (configurable per dimension). Planets, moons, space stations and motherships stay void. Arriving
over a sea still puts a cobblestone patch under your feet. Vanilla's ocean biome spawns no animals, so in an ocean world it
gets the plains' farm animals (they still need lit grass).

**Space.** Every void planet and moon gets a landing platform the first time you arrive, its centre made of that body's
own stone, and rocket landers are steered onto it. On a planet lava and that body's own Void Pump fluid make the local stone, and
its crushed stone washes in the sluice into that body's GregTech ores (up to rocket tier 4; GT's Void Miner takes over
beyond). The asteroid belts (the Asteroids, the Kuiper Belt, the Mehen Belt), which GT's Void Miner can't mine, get ore
tables of their own from GT's asteroid veins.

**Dungeon beacons.** The rocket schematics of tier 2 to 8 come from the boss dungeons of the Moon, Mars, Ceres, Io,
Enceladus, Proteus and Pluto, which void bodies don't have. A Dungeon Beacon (Assembler, at the voltage GTNH reaches
the body: Moon HV, Mars EV, Ceres and Io IV, Enceladus LuV, Proteus ZPM, Pluto UV; 16 of the body's stone dust, a
Sensor, circuits, plates and an Eye of Ender) used on a block of its own body, the landing platform included, builds a
closed 17x12x17 room of that body's dungeon brick beside it with Galacticraft's or GalaxySpace's own boss spawner and
treasure chest. Walk in, the boss appears; it drops its key and fills the chest with the schematic, exactly as in a
real dungeon. The room never replaces a block, and isn't built within 100 blocks of another treasure chest of its
kind; used on the spawner of a room whose boss was beaten, a beacon wakes the boss again.

**The End.** End Portal Frames (HV Assembler) and end stone (HV Chemical Reactor) are machine-made; crushed end stone
(2x2 end stone dust) washes into the End's drops, Hardcore Ender Expansion's island loot included (Ectoplasm, Arcane
Shards, Stardust, Instability Orbs), and the Genesis Chamber hatches its island mobs and both mini-bosses (the Ender Eye
and the Fire Fiend). The Ender Dragon and Draconic Evolution's chaos islands still generate in the void End.

**Stone Age.**
- **Sluices:** seven tiers, Wooden, Bronze, Steel, Aluminium, Stainless Steel, Titanium and Tungstensteel, with meshes
  from Twig to Tungstensteel; a sluice takes meshes up to its own tier. Twig, String and Iron meshes are hand-made;
  the Iron Mesh plays the iron pickaxe's part and finds the rest of the iron family (magnetite, limonites, banded
  iron). Dirt, gravel, sand, the Dust block and crushed
  netherrack give GregTech raw ores, gems and seeds, each pool gated by mesh tier; crushed end stone and crushed planet
  stones (2x2 of the stone's dust) come later. Soul sand washed in lava gives nether wart, glow flowers and the
  Nether's trees and mushrooms. Gravel washed by a sluice standing in the Twilight Forest gives that dimension's own
  GregTech veins and small ores with GregTech's weights (Thaumcraft's infused ores from a Steel mesh), and ores GT
  makes only there leave the Overworld pools. **Rubble**, hammered from mossy cobblestone or cracked stone bricks, washes up the loot
  of dungeon, mineshaft, village, temple and stronghold chests, rolled live from Forge's chest tables so every mod's
  additions come through. Pools give items and raw ores, never ore blocks. Steel and up are made in
  the Assembler at LV to IV and add, tier by tier, pulling from chests and tanks, washing several blocks at once, an
  output buffer, bonus rolls and a filter; all stay unpowered.

  Wooden, Bronze and Steel sluices throw their results off the end of the chute, for a hopper to catch; from Aluminium
  up they go straight into a chest there. Times below are with a Twig Mesh; each finer mesh washes 25% faster (the mesh
  tooltip shows the time per block in the sluice it fits).

  | Sluice | Made | Best mesh | Blocks / time | Slots, tank | Adds |
  |---|---|---|---|---|---|
  | Wooden | hand, GT tools | Iron | 1 / 180 s | 1, 4 B | water only, hand-loaded |
  | Bronze | hand, bronze plates | Bronze | 1 / 100 s | 1, 16 B | lava, hoppers and pipes load it |
  | Steel | LV Assembler | Steel | 1 / 70 s | 2, 32 B | pulls blocks from chests and fluid from any tank beside or above |
  | Aluminium | MV Assembler | Aluminium | 2 / 80 s | 3, 48 B | results straight into a chest; output buffer: keeps results, pipes pull them |
  | Stainless Steel | HV Assembler | Stainless | 3 / 75 s | 4, 64 B | 5% bonus roll per block |
  | Titanium | EV Assembler | Titanium | 4 / 60 s | 6, 96 B | 10% bonus roll |
  | Tungstensteel | IV Assembler | Tungstensteel | 6 / 52.5 s | 8, 128 B | 15% bonus roll, filter (sneak-right-click with the item) |
- **Stone generation by dimension:** each place makes its own stone from lava and its signature fluid, as an in-world
  generator like vanilla's cobble gen: blood makes netherrack in the Nether, the new Chorus Juice (chorus fruit in the
  Fluid Extractor) end stone in the End, and on a planet the fluid its Void Pump brings up makes its stone (Io and
  Venus use their molten lead, Mercury its molten iron). End stone uses its fluid up at about a dozen blocks a bucket,
  planet stone at about eight. Gases (helium-3, methane, oxygen...) get no bucket: the Vacuum Freezer liquefies them
  (GT's Liquid Oxygen and Liquid Nitrogen, new liquids for the rest), and the liquid is what you pour. Fluid blocks and
  buckets for every liquid used.
- **Barrels:** rain collection, composting, clay, mud and slime; the Stone Barrel makes netherrack from lava +
  glowstone, soul sand from lava + sand, GregTech's marble, basalt and granites from lava set around bone meal,
  gravel, flint or clay (Chisel's limestone from water + bone meal in a Wooden Barrel), and the local stone of the Nether, the End or a planet from its hot fluid with
  that place's signature fluid poured on top.
- **Crucibles:** Wooden for water, Unfired → Fired for lava from cobblestone. The Fired Crucible needs a torch or fire
  under it, and both are used up so a cobblestone generator can't make free lava: a torch melts a bucket in 6 minutes and
  burns out after 4, leaving a stick; fire melts a bucket in a
  minute and goes out. Lava is no heat source. Each crucible has its own NEI page.
- **Dust block**, pebbling (slow and hungry on purpose: a few percent Stone Dust and about 1% flint a click, a start
  and never a farm), and **Reclamation Bone Meal**, made by dropping one bone meal, apatite dust, dirt, sapling and
  redstone dust into water (single items only, and no machine recipe: it stands in for the grind of exploring), which grows the saplings, crops and flowers of the biome or
  dimension it is used in: the Overworld's saplings and flowers, the Twilight Forest's trees, and on
  Barnarda C and Amun-Ra's planets the saplings of their own trees (and Barnarda C grass to plant them on), and on
  T Ceti E its seaweed and surface block. On those planets it works on any grass or dirt you bring.

**Machines.**
- **Steam Stone Generator** and **Steam Sluice** (steam multiblocks, bronze or high-pressure steel): cobble, stone and
  netherrack from water + lava, and several blocks washed at once with the sluice's own pools and meshes. The Steam
  Sluice's troughs fill themselves from its input hatch (water, or lava for netherrack and soul sand) and boil dry in a
  puff of steam when the hatch switches fluid.
- **Void Extractor, Void Pump, Void Excavator:** raw ores and underground fluids of the dimension they stand in, from
  GregTech's own Void Miner and drilling-rig tables, gated by voltage and rocket tier the way GTNH reaches each world.
  The Void Extractor (LV–EV, single block) works at home, on the Moon from HV and on Mars, Phobos and Deimos at EV; the
  Void Excavator (IV multiblock, 32 raw ores per 20 s on an IV hatch, twice as fast for 4x the EU/t per hatch tier
  above) adds rocket tier 3 to 5 worlds: the Asteroids, Ceres, Jupiter's
  moons, Ross128b, Io, Venus and Mercury, and with a LuV hatch the rocket tier 5 worlds (Saturn's and Uranus's moons,
  Ross128ba), since GregTech's Void Miner needs ZPM parts. Tier 6 and up is the Void Miner's, which stays faster. The
  Void Pump (MV multiblock) keeps working further out at each world's own voltage.
- **Biome Catalysts** change a chunk's biome: in the **Biome Shrine**, a Thaumcraft ritual (8 catalysts a chunk, 48 for
  2x2, 112 for 3x3), or without Thaumcraft in the **Biome Changer** machine.
- **Genesis Chamber:** the spawn eggs and blocks that only worldgen used to give.

**Quality of life.** Grid tool rules: hammer in the world, mortar in the grid.

**Other dimensions and side lines.** An obelisk placer (EV) opens Thaumcraft's Outer Lands; steeleaf and knightmetal
have machine recipes; Reclamation Bone Meal grows Twilight Forest saplings in the Twilight Forest. The Twilight
Forest bosses' Vending Machine eggs each want a proof block from the boss's structure; Assembler recipes make each one
from the previous boss's trophy (kept): Nagastone (LV), a Lich Bone (MV), Mazestone Mosaic (MV), the smoking block
for the Fire Jet (HV) and Underbrick (HV). With Applied
Energistics 2, an HV Laser Engraver makes the four inscriber presses from Sky Stone (compressed from the Sky Stone Dust
the sluice washes out), since there are no meteorites to loot.

**Magic.** With Thaumcraft, a GTNH Nihilo tab in the Thaumonomicon: a guide to magic in a void world, crucible
recipes for mycelium, podzol and quicksand (Witchery's Book of Biomes needs them) and for tainted goo and tendrils,
infusions that graft a Robust Twilight Oak sapling into the four Twilight Forest magic tree saplings, and the Node
Seed: infuse it with phials of essentia and plant it to grow a small aura node of those aspects. Every item in the mod
has aspects. With Botania, mana alchemy for the same soils and a Lexica Botania entry on botany in the void.
With Blood Magic, the Ritual of the Sifting Tide: sluices around it wash every block a second time for 40 LP. Each
part only runs when its mod is installed.

Full GuideNH support.

## Quest book

The jar carries a reworked GTNH 2.9 quest book for void worlds: every quest has a void-world route, from the first
tree to the Stargate. It is on by default (`questBook=true` in `config/gtnhnihilo.cfg`): it is installed over
`config/betterquesting/DefaultQuests`, the original is kept as `DefaultQuests-original` and put back if you set the
option to false. New worlds pick it up on their own; for an existing world run `/bq_admin default load`.

## Textures

The jar's textures are drawn to sit with stock GT New Horizons (vanilla-style wood, string and item shading). Playing
with the Modernity resource pack? Add the **GTNH Nihilo Modernity Patch** resource pack and put it above Modernity:
it swaps in versions drawn to match Modernity, including a bucket liquid shaped for Modernity's bucket.

## Configuration

Every part can be switched off in `config/gtnhnihilo.cfg`, category `modules`: `sieving`, `gridToolRules`,
`voidMachines`, `livingMachines`, `steamMachines`, `endgame`, `voidBosses`, `landingPlatform`, `stoneGeneration`,
`planetStoneBarrel`, `voidPumpExtraFluids`, `dungeonBeacons`, `rubble`, `magicIntegration`, `nodeSeeds`, `ae2Presses`,
`voidRescue`, `questBook`.

The `void` category switches the void world off, excludes dimensions, or (`onlyNihiloWorldType=false`) makes every
world void whatever its type. `rubble.lootBlacklist` lists items a rubble roll never gives.

## For addon authors

Landing platforms have a hook: `LandingPlatforms.addListener((world, x, y, z, data) -> ...)`
(`com.skyth.gtnhnihilo.world`), registered during mod loading. It is called every time a dimension's platform is
looked up, right after it is first built, with the platform's centre. Keep your own "already done" flags in
`data.extra` (saved with the platform) and call `data.markDirty()` after changing them.

## Building

```
./gradlew build
```

The jar is written to `build/libs/`. For a release, name the GTNH version first: `VERSION=2.9.2-1.0.0 ./gradlew build`
gives `gtnhnihilo-2.9.2-1.0.0.jar`.

The reworked quest book is not kept in this repository. The jars on CurseForge carry it; a jar built from source has
none unless a `DefaultQuests` folder is found at `../.minecraft/config/betterquesting/DefaultQuests`.

## License

The code is MIT, see [LICENSE](LICENSE). The textures are drawn for GTNH Nihilo or edited from Minecraft's own; see
[CREDITS.txt](CREDITS.txt), which the jar also carries.
