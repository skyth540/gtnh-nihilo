---
navigation:
  title: Steam Stone Generator
  parent: /steam/steam_index.md
  icon: gregtech:gt.blockmachines:17430
  position: 70
item_ids:
  - gregtech:gt.blockmachines:17430
bindings:
  - {type: "betterquesting", id: "DlbS3W17VI6SVU0nfGPQpw=="}
---

# Steam Stone Generator

<GameScene zoom="3" interactive={true} width="200" height="190" align="right" wrap="square">
  <ImportStructureLib controller="gregtech:gt.blockmachines:17430" />
</GameScene>

Makes cobblestone and netherrack in bulk from water, lava and steam.

## Building it

5x5 with the corners cut, 7 high, hollow inside. Top to bottom: a lid of gear boxes, a hoop of pipe casings, three rings of casing (the controller is in the middle one), another hoop of pipes, and a floor of fireboxes.

| Part | Low pressure | High pressure |
| --- | --- | --- |
| Casing (at least 45) | Bronze Plated Bricks | Solid Steel Machine Casing |
| Lid (9) | Bronze Gear Box Casing | Steel Gear Box Casing |
| Hoops (24) | Bronze Pipe Casing | Steel Pipe Casing |
| Floor (9) | Bronze Firebox Casing | Steel Firebox Casing |

All four kinds must be the same pressure. Hatches go on any casing: a Steam Hatch, a Steam Input Bus, a Steam Output Bus and an Input Hatch.

## Recipes

Put a programmed circuit in the input bus to choose.

| Circuit | Inputs | Output | Time (low pressure) |
| --- | --- | --- | --- |
| 1 | Water + lava, kept | Cobblestone | 0.8 s |
| 3 | Glowstone dust + 1,000 L lava | 1 netherrack | 5 s |
| 4 | Blood + lava, kept, Nether only | Netherrack | 0.8 s |

Cobblestone and blood netherrack don't use up their fluids, but the input hatches must hold 8,000 L of each (a full ULV Input Hatch). Steam is the cost: at low pressure it makes 10 cobblestone a second for 160 L/t of steam. It runs 8 at once. High pressure takes half the time and twice the steam.

Glowstone netherrack uses its lava. Feed it from [Fired Crucibles](../stone_age/crucibles.md) or a lava pump.

For smooth stone, smelt the cobblestone.

&[All recipes in NEI](nei:handler?handlerId=gtnhnihilo.recipe.steamstone)

<RecipeFor id="gregtech:gt.blockmachines:17430" handlerName="crafting" fallbackText="Bronze plates, a bronze gear, bronze fluid pipes, a Stone Barrel and a wrench." />
