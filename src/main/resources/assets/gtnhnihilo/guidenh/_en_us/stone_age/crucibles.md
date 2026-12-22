---
navigation:
  title: Crucibles
  parent: /stone_age/stone_age_index.md
  icon: gtnhnihilo:crucible:1
  position: 60
item_ids:
  - gtnhnihilo:crucible:*
bindings:
  - {type: "betterquesting", id: "-YInpzvSW5u-7nODCz3ycg=="}
  - {type: "betterquesting", id: "L9UfTVMoVUaQ1GCOSMIOZw=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAEQg=="}
---

# Crucibles

<GameScene interactive={true} width="200" height="160" align="right" wrap="square">
  <ImportStructure src="/assets/scenes/crucibles.snbt" />
  <BlockAnnotation pos="0 1 0" color="#FFB347">A torch under the Fired Crucible heats it</BlockAnnotation>
</GameScene>

Melts items into a fluid. Holds 4,000 L, plus 4,000 L still melting. Hoppers put items in and pipes take the fluid out.

## Wooden Crucible: water

No heat needed. A bucket takes 25 seconds.

| Item | Water |
| --- | --- |
| Leaves | 250 L |
| Sapling | 100 L |
| Cactus | 500 L |
| Snow block, ice | 1,000 L |

## Fired Crucible: lava

Needs heat right under it.

| Item | Lava |
| --- | --- |
| Cobblestone, stone | 250 L |
| Gravel | 200 L |
| Netherrack, obsidian | 1,000 L |

| Heat under it | Speed | Lasts |
| --- | --- | --- |
| Torch | 1 bucket in 6 minutes | 4 buckets, then the torch burns out |
| Fire (lit netherrack) | 1 bucket a minute | 1 bucket, then it goes out |

Lava doesn't count as heat.

&[Everything a Wooden Crucible melts](nei:handler?handlerId=gtnhnihilo.recipe.crucible)

&[Everything a Fired Crucible melts](nei:handler?handlerId=gtnhnihilo.recipe.crucible_fired)
