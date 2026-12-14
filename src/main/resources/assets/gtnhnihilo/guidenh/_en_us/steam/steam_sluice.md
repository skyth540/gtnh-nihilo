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

A steam multiblock that washes 8 blocks at once with the same tables as a [sluice](../sifting/sluices.md). It finds nothing a placed sluice can't. A high-pressure one washes as much as about 7 Steel Sluices.

## Building it

5 wide, 4 high, 8 long: three glass troughs stepping down from the back to the controller at the front. **Leave the troughs empty.** The machine fills them itself.

| Part | Low pressure | High pressure |
| --- | --- | --- |
| Casing (at least 45) | Bronze Plated Bricks | Solid Steel Machine Casing |
| Gear boxes (12, under the troughs) | Bronze Gear Box Casing | Steel Gear Box Casing |
| Trough walls (22) | Any glass | Any glass |

Hatches go on any casing: a **Steam Hatch**, a **Steam Input Bus** for blocks and the mesh, a **Steam Output Bus**, and an **Input Hatch** for water or lava.

## Running it

1. Put a mesh in the input bus. It is never used up. Meshes up to Bronze work at low pressure, up to Steel at high pressure. The best one in the buses counts.
2. Fill the input hatch with water (or lava for Crushed Netherrack and soul sand).
3. Add blocks to wash and steam.

The first time, it fills each of the 18 trough blocks with 1,000 L from the input hatch, so have 18,000 L ready. After that each washed block uses 100 L.

| | Low pressure | High pressure |
| --- | --- | --- |
| Blocks at once | 8 | 8 |
| Time per batch, Twig Mesh | 160 s | 80 s |
| Steam | 20 L/t | 40 L/t |

Finer meshes are faster, as in a placed sluice: a Bronze Mesh makes low pressure 1.75 times as fast as Twig, and a Steel Mesh makes high pressure twice as fast.

To switch between water and lava, let the hatch run low and fill it with the other fluid. The troughs boil dry and refill.

> [!WARNING]
> A Steam Output Bus holds 4 stacks. Gravel can give more than 4 different things in one batch, and the sluice stops when the bus is full. Use several output buses or keep them emptied.

<RecipeFor id="gregtech:gt.blockmachines:17431" handlerName="crafting" fallbackText="Bronze plates, a bronze gear, bronze fluid pipes, a Bronze Sluice and a hammer." />
