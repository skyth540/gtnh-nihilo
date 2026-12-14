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

A crucible melts items into a fluid. It holds 4,000 L of fluid and up to 4,000 L more still waiting to melt. Put items in by right-click or hopper. Take the fluid out with a bucket or a pipe on any side.

A [sluice](../sifting/sluices.md) beside or under a crucible draws from it on its own.

## Wooden Crucible: water

Melts into water, no heat needed, a bucket every 25 seconds.

| Item | Water |
| --- | --- |
| Leaves | 250 L |
| Sapling | 100 L |
| Cactus | 500 L |
| Snow block, ice | 1,000 L |

<RecipeFor id="gtnhnihilo:crucible:0" handlerName="crafting" />

## Fired Crucible: lava

Melts stone into lava, but only with heat right under it.

| Item | Lava |
| --- | --- |
| Cobblestone, stone | 250 L |
| Gravel | 200 L |
| Netherrack, obsidian | 1,000 L |

| Heat under it | Speed | Lasts |
| --- | --- | --- |
| Torch | 1 bucket in 6 minutes | 4 buckets, then the torch burns out |
| Fire (lit netherrack) | 1 bucket a minute | 1 bucket, then it goes out |

Lava doesn't count as heat, so a crucible can't feed itself.

### Making one

Line a Wooden Crucible with unfired clay bricks (clay balls in a brick form) and Fireclay Dust and wet it with a water bucket. That gives an **Unfired Crucible**. Smelt it in a furnace.

<RecipeFor id="gtnhnihilo:crucible:2" handlerName="crafting" />

&[Everything a Wooden Crucible melts](nei:handler?handlerId=gtnhnihilo.recipe.crucible)

&[Everything a Fired Crucible melts](nei:handler?handlerId=gtnhnihilo.recipe.crucible_fired)
