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

Makes cobblestone and netherrack.

## Building it

| Part | Low pressure | High pressure |
| --- | --- | --- |
| Casing (at least 45) | Bronze Plated Bricks | Solid Steel Machine Casing |
| Lid (9) | Bronze Gear Box Casing | Steel Gear Box Casing |
| Hoops (24) | Bronze Pipe Casing | Steel Pipe Casing |
| Floor (9) | Bronze Firebox Casing | Steel Firebox Casing |

All four kinds must be the same pressure. Hatches go on any casing: a Steam Hatch, a Steam Input Bus, a Steam Output Bus and an Input Hatch.

## Recipes

| Circuit | Inputs | Output | Time (low pressure) |
| --- | --- | --- | --- |
| 1 | Water + lava, kept | Cobblestone | 0.8 s |
| 3 | Glowstone dust + 1,000 L lava | 1 netherrack | 5 s |
| 4 | Blood + lava, kept, Nether only | Netherrack | 0.8 s |

It runs 8 at once, for 160 L/t of steam at low pressure. High pressure takes half the time and twice the steam.

Where fluids are kept, the input hatches must still hold 8,000 L of each (a full ULV Input Hatch).

&[All recipes in NEI](nei:handler?handlerId=gtnhnihilo.recipe.steamstone)
