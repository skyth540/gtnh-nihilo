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

You start on one dirt block at X 0, Z 0 with an oak tree on it.

## World types

Pick one on the Create New World screen.

| World type | What you get |
| --- | --- |
| **GTNH Nihilo** | Every dimension is empty. |
| **GTNH Nihilo Ocean** | Every dimension has a sea down to bedrock: water in the Overworld and the Twilight Forest, lava in the Nether, Ender Goo in the End. Planets stay empty. Your tree stands at sea level. |

On a server, set `level-type=gtnhnihilo` or `level-type=gtnhnihilo_ocean` in `server.properties`.

## What is still there

Every dimension keeps its biomes, its mob spawns and the bounds of its structures, even though nothing is built. That is why:

- Mobs spawn on dark blocks you place, as they would in that biome.
- Blazes and wither skeletons spawn inside the invisible bounds of a Nether fortress. See [Nether Fortresses](nether_fortress.md).
- The End's dragon still spawns, and Draconic Evolution's chaos islands still generate. See [The End](../endgame/the_end.md).
- Tinkers' Construct slime islands still float in the Overworld sky.

Nothing else generates: no ores, no trees, no dungeons, no villages, no oil.

## One biome

The whole Overworld is **Plains**, or **Ocean** on an ocean world. Mobs, bees and crops that want another biome need a [Biome Shrine](../living/biome_shrine.md).

## Dimensions that stay normal

Some dimensions are built by their own mod and are left alone: Thaumcraft's Outer Lands, Witchery's Spirit World, Torment and Mirror, Thaumic Tinkerer's Bedrock Dimension, Thaumic Horizons' pocket plane, Personal Dimensions, Gadomancy's dimension, Galacticraft space stations and Amun-Ra motherships.
