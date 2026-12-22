---
navigation:
  title: Steam Sluice
  parent: /steam/steam_index.md
  icon: gregtech:gt.blockmachines:17431
  position: 80
item_ids:
  - gregtech:gt.blockmachines:17431
bindings:
  - {type: "betterquesting", id: "NjFJu28sXy6kb7mPbDoFTg=="}
---

# Steam Sluice

<GameScene zoom="2.5" interactive={true} width="260" height="190">
  <ImportStructureLib controller="gregtech:gt.blockmachines:17431" />
</GameScene>

Washes 8 blocks at once, with the same drops as a [sluice](../sifting/sluices.md).

## Building it

**Leave the troughs empty.** The machine fills them itself, with 18,000 L from the input hatch.

| Part | Low pressure | High pressure |
| --- | --- | --- |
| Casing (at least 45) | Bronze Plated Bricks | Solid Steel Machine Casing |
| Gear boxes (12, under the troughs) | Bronze Gear Box Casing | Steel Gear Box Casing |
| Trough walls (22) | Any glass | Any glass |

Hatches go on any casing: a **Steam Hatch**, a **Steam Input Bus** for blocks and the mesh, a **Steam Output Bus**, and an **Input Hatch** for water or lava.

## Running it

Put any mesh in the input bus. It isn't used up. Each washed block uses 100 L of water, or lava for Crushed Netherrack and soul sand.

| | Low pressure | High pressure |
| --- | --- | --- |
| Blocks at once | 8 | 8 |
| Time per batch, String Mesh | 160 s | 80 s |
| Steam | 20 L/t | 40 L/t |

A Flint Mesh is 1.25 times as fast, a Bronze Mesh 1.75 times.

To switch between water and lava, let the hatch run low and fill it with the other fluid.

A Steam Output Bus holds 4 stacks, and gravel can give more than 4 different things. Use more than one, or keep it emptied.
