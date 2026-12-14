---
navigation:
  title: Void Excavator
  parent: /void_mining/void_mining_index.md
  icon: gregtech:gt.blockmachines:17425
  position: 70
item_ids:
  - gregtech:gt.blockmachines:17425
bindings:
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAGCQ=="}
---

# Void Excavator

<GameScene zoom="4" interactive={true} width="200" height="200" align="right" wrap="square">
  <ImportStructureLib controller="gregtech:gt.blockmachines:17425" />
</GameScene>

An IV multiblock that mines **32 Raw Ores every 20 seconds** from the dimension it stands in, at 7,680 EU/t. It overclocks like GT's Ore Drilling Plant: each energy hatch tier above IV makes it twice as fast for 4x the EU/t (10 seconds at LuV, 5 at ZPM).

## Building it

The same hollow 3x3x3 cube as the [Void Pump](void_pump.md), in **Robust Tungstensteel Machine Casings** (at least 14), with an Energy Hatch, an Output Bus and a Maintenance Hatch. The output bus must have room for all 32 ores or it waits.

## Where it works

| Rocket tier | Bodies | Energy Hatch |
| --- | --- | --- |
| 0 to 4 | Home dimensions, Moon, Mars and its moons, the Asteroids, Ceres, Jupiter's moons, Venus, Mercury, Ross128b | IV |
| 5 | Saturn's and Uranus's moons, Ross128ba | LuV |
| 6 and up | | Too far out: build GregTech's Void Miner |

The Kuiper and Mehen belts also work, with the hatch tier those belts need.

&[Every dimension's ore table in NEI](nei:handler?handlerId=gtnhnihilo.recipe.voidores)

<RecipeFor id="gregtech:gt.blockmachines:17425" handlerName="assembler" fallbackText="IV Assembler: IV hull, 4 IV motors, 2 IV pumps, 4 IV circuits, 4 Tungstensteel gears, a Titanium Mesh." />
