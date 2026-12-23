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

Mines **32 Raw Ores every 20 seconds** from the dimension it stands in, at 7,680 EU/t. Each energy hatch tier above IV makes it twice as fast for 4x the EU/t (10 seconds at LuV, 5 at ZPM).

The [air](../void_world/dimension_air.md) of its dimension in an Input Hatch makes it 2x as fast, frozen air 4x. It takes 10,000 L/s with an IV energy hatch, twice as much for each tier above.

## Building it

At least 14 **Robust Tungstensteel Machine Casings**. An Energy Hatch, an Output Bus and a Maintenance Hatch go on any casing. The output bus needs room for all 32 ores.

## Where it works

| Rocket tier | Bodies | Energy Hatch |
| --- | --- | --- |
| 0 to 4 | Home dimensions, Moon, Mars and its moons, the Asteroids, Ceres, Jupiter's moons, Venus, Mercury, Ross128b | IV |
| 5 | Saturn's and Uranus's moons, Ross128ba | LuV |
| 6 and up | | Too far out: build GregTech's Void Miner |

The Kuiper and Mehen belts also work, with the hatch tier those belts need.

&[Every dimension's ore table in NEI](nei:handler?handlerId=gtnhnihilo.recipe.voidores)
