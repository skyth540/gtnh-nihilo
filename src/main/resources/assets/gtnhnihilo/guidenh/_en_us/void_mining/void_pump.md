---
navigation:
  title: Void Pump
  parent: /void_mining/void_mining_index.md
  icon: gregtech:gt.blockmachines:17424
  position: 80
item_ids:
  - gregtech:gt.blockmachines:17424
bindings:
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAC_Q=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAALqw=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAALzA=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAGzg=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAGzw=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAFvQ=="}
---

# Void Pump

<GameScene zoom="4" interactive={true} width="200" height="200" align="right" wrap="square">
  <ImportStructureLib controller="gregtech:gt.blockmachines:17424" />
</GameScene>

Pumps the underground fluids of the dimension it stands in. It never runs dry.

## Building it

At least 14 **Solid Steel Machine Casings**. An Energy Hatch, an Output Hatch, a Maintenance Hatch and an optional Input Bus for the circuit go on any casing.

## Choosing the fluid

A programmed circuit picks the fluid.

## Power

Each hatch tier above the lowest doubles the fluid for four times the EU.

## Air

The [air](../void_world/dimension_air.md) of its dimension in an Input Hatch gives 4x the fluid, frozen air 16x. It takes 10,000 L/s with an IV energy hatch, twice as much for each tier above and half for each below.

## Fluids at home and nearby

| Where | Hatch | Circuit: fluid (L/s at that hatch) |
| --- | --- | --- |
| Overworld | MV | 1 Natural Gas 180, 2 Heavy Oil 312, 3 Light Oil 180, 4 Medium Oil 312, 5 Oil 312 |
| Moon | HV | 1 Helium-3 212, 2 Salt Water 100 |
| Mars | EV | 1 Chlorobenzene 200, 2 Salt Water 200, 3 Bacterial Sludge 100 |
| Europa | IV | 1 Distilled Water 1750, 2 Extra Heavy Oil 100, 3 Salt Water 400 |
| Callisto | IV | 1 Liquid Air 100, 2 Oxygen 100 |
| Io | IV | 1 Carbon Dioxide 375, 2 Molten Lead 325, 3 Sulfuric Acid 175 |
| Venus | IV | 1 Carbon Dioxide 750, 2 Molten Lead 800, 3 Sulfuric Acid 125 |
| Mercury | IV | 1 Helium-3 400, 2 Molten Iron 200 |
| Titan | LuV | 1 Ethane 100, 2 Methane 400 |

&[Every dimension's fluids in NEI](nei:handler?handlerId=gtnhnihilo.recipe.voidfluids)

The Nether, the End and the Twilight Forest have no fluids. Neither do bodies missing from GregTech's list, such as Phobos, Deimos, Ceres and Ganymede.
