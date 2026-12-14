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

Pumps the fluids GregTech's drilling rigs would find in that dimension: oil and natural gas at home, helium-3 on the Moon, and so on. It never runs dry, and any number of pumps can work side by side.

## Building it

A hollow 3x3x3 cube of **Solid Steel Machine Casings** (at least 14), with the controller in the middle of the front. The centre stays empty. On any casing:

- an Energy Hatch,
- an Output Hatch,
- a Maintenance Hatch,
- an Input Bus, if you want to put the circuit there instead of in the controller.

## Choosing the fluid

A programmed circuit picks the fluid: circuit 1 is the first fluid on the list, 2 the second, and so on. Look at the pump with a scanner to see its list.

## Power

At home it needs an MV Energy Hatch. Further out it needs more: HV on the Moon, EV on Mars, IV for Jupiter's moons, Venus, Io and Mercury, and so on. Each tier above that doubles the fluid for four times the EU.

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

These numbers come from GregTech's fluid list and change with its config. NEI shows the current list:

&[Every dimension's fluids in NEI](nei:handler?handlerId=gtnhnihilo.recipe.voidfluids)

> [!NOTE]
> The Nether, the End and the Twilight Forest have no fluids. Neither do bodies missing from GregTech's list, such as Phobos, Deimos, Ceres and Ganymede.

<RecipeFor id="gregtech:gt.blockmachines:17424" handlerName="assembler" fallbackText="MV Assembler: MV hull, 4 MV pumps, 4 MV circuits, 2 large steel fluid pipes, an Aluminium Mesh." />
