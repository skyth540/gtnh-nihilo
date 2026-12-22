---
navigation:
  title: An Empty World
  parent: /void_world/void_world_index.md
  icon: minecraft:dirt
  position: 90
bindings:
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAHKg=="}
---

# An Empty World

<GameScene zoom="3" interactive={true} width="180" height="200" align="right" wrap="square">
  <ImportStructure src="/assets/scenes/start_tree.snbt" />
</GameScene>

## World types

| World type | What you get |
| --- | --- |
| **GTNH Nihilo** | Every dimension is empty. |
| **GTNH Nihilo Ocean** | Every dimension has a sea down to bedrock: lava in the Nether, Ender Goo in the End, water everywhere else. Planets stay empty. Your tree stands at sea level. |

On a server, set `level-type=gtnhnihilo` or `level-type=gtnhnihilo_ocean` in `server.properties`.

## What is still there

- Each biome's own mobs.
- Blazes and wither skeletons, in the [Nether](nether_fortress.md).
- The dragon and Draconic Evolution's chaos islands, in [the End](../endgame/the_end.md).
- Tinkers' Construct slime islands, in the Overworld sky.

## One biome

The whole Overworld is **Plains**, or **Ocean** on an ocean world. Mobs, bees and crops that want another biome need a [Biome Shrine](../living/biome_shrine.md).

## Dimensions that stay normal

Thaumcraft's Outer Lands, Witchery's Spirit World, Torment and Mirror, Thaumic Tinkerer's Bedrock Dimension, Thaumic Horizons' pocket plane, Personal Dimensions, Gadomancy's dimension, Galacticraft space stations and Amun-Ra motherships.
