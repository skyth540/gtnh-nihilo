---
navigation:
  title: Sluices
  parent: /sifting/sifting_index.md
  icon: gtnhnihilo:sluice:0
  position: 90
item_ids:
  - gtnhnihilo:sluice:*
  - gtnhnihilo:sluice_steel
  - gtnhnihilo:sluice_aluminium
  - gtnhnihilo:sluice_stainless
  - gtnhnihilo:sluice_titanium
  - gtnhnihilo:sluice_tungstensteel
bindings:
  - {type: "betterquesting", id: "fL5kzv8AWD6VoEuC8U8A7w=="}
  - {type: "betterquesting", id: "LLNvqKc_V8GDSD-_fpTCvw=="}
  - {type: "betterquesting", id: "xsYc-aYtXcWTeM-4Pqs2dw=="}
  - {type: "betterquesting", id: "jSrMa_gGUOKk2R1O2OlhoA=="}
  - {type: "betterquesting", id: "y_guJqQeXdyLLl1lL1IKKQ=="}
  - {type: "betterquesting", id: "FJs6sYBuUDCJ0y0gyTbn0A=="}
  - {type: "betterquesting", id: "yaHx-ZvBW7yF2072v96apg=="}
---

# Sluices

<GameScene interactive={true} width="240" height="180" align="right" wrap="square">
  <ImportStructure src="/assets/scenes/sluice_wooden.snbt" />
  <BlockAnnotation pos="1 2 1" color="#4FA3FF">Mesh and blocks go in here</BlockAnnotation>
  <BlockAnnotation pos="1 2 0" color="#4FA3FF">A barrel next to it keeps the water topped up</BlockAnnotation>
  <BlockAnnotation pos="3 1 1" color="#FFD24C">Results drop into this hopper</BlockAnnotation>
</GameScene>

A sluice washes blocks in water. It takes up two blocks. Place it facing where you want the results to come out.

- Right-click with a mesh to fit it. The old mesh comes back.
- Sneak + right-click with an empty hand to take the mesh out.
- Right-click with gravel, sand, Dust and so on to load it. Each slot holds one stack of one kind.
- Right-click with a bucket or cell of water to fill it. An empty one takes the water back.
- Right-click with an empty hand to see what's missing.

Every washed block uses **100 L** of water. Results drop off the far end. Put a hopper or a block there so nothing falls into the void.

The mesh decides what can be found and how fast. See [Meshes](meshes.md) and [What Washes Out](pools.md).

## Tiers

A sluice takes meshes up to its own metal.

{: widths="150,60,60,60,60,170" }
| Sluice | Parallels | Seconds | Slots | Tank | Also |
| --- | --- | --- | --- | --- | --- |
| <ItemLink id="gtnhnihilo:sluice:0" showIcon="left" /> | 1 | 180 | 1 | 4,000 L | Water only. Meshes up to Iron. |
| <ItemLink id="gtnhnihilo:sluice:1" showIcon="left" /> | 1 | 100 | 1 | 16,000 L | Lava too. Hoppers and pipes can load it. |
| <ItemLink id="gtnhnihilo:sluice_steel" showIcon="left" /> | 1 | 70 | 2 | 32,000 L | Pulls blocks and fluid from inventories and tanks next to it. |
| <ItemLink id="gtnhnihilo:sluice_aluminium" showIcon="left" /> | 2 | 80 | 3 | 48,000 L | Puts results straight into a chest at the far end. |
| <ItemLink id="gtnhnihilo:sluice_stainless" showIcon="left" /> | 3 | 75 | 4 | 64,000 L | 5% chance of a second roll per block. |
| <ItemLink id="gtnhnihilo:sluice_titanium" showIcon="left" /> | 4 | 60 | 6 | 96,000 L | 10% second roll. |
| <ItemLink id="gtnhnihilo:sluice_tungstensteel" showIcon="left" /> | 6 | 52.5 | 8 | 128,000 L | 15% second roll. A filter. |

Seconds are for one batch with a Twig Mesh. A finer mesh is faster: an Iron Mesh takes a Wooden Sluice down to 2 minutes a block, and a Tungstensteel Sluice with a Tungstensteel Mesh washes 6 blocks every 17.5 seconds. Sluices are cheap. Build a lot of them.

### Water without buckets

Every sluice draws water or lava once a second from a Wooden Barrel, Stone Barrel or Crucible beside it or above it. A barrel in the rain keeps a Wooden Sluice going on its own. From Steel up, any tank next to it works.

### Lava

From Bronze up a sluice can hold lava instead of water, for [Crushed Netherrack and soul sand](pools.md). It holds one fluid at a time. A block that needs the other fluid waits in its slot.

### Results

Up to Steel, results drop off the far end. Put a hopper under it. From Aluminium up they go into an inventory at the far end or under it. What doesn't fit waits in a 9-slot buffer that pipes can empty. When the buffer is full, the rest drop off the far end.

The Tungstensteel Sluice has a filter: sneak + right-click with an item, and only that item comes out the far end. Everything else goes into an inventory under the mesh end. Sneak + right-click with an empty hand twice to clear it.

## Recipes

<RecipesFor id="gtnhnihilo:sluice:0" handlerName="crafting" limit="1" />
<RecipesFor id="gtnhnihilo:sluice:1" handlerName="crafting" limit="1" />

The metal sluices are made in the Assembler, each from the one before it:

<RecipeFor id="gtnhnihilo:sluice_steel" handlerName="assembler" />

<RecipeFor id="gtnhnihilo:sluice_aluminium" handlerName="assembler" />

&[See every sluice recipe in NEI](nei:recipes?id=gtnhnihilo:sluice_tungstensteel)

> [!TIP]
> The [Steam Sluice](../steam/steam_sluice.md) washes 8 blocks at a time on steam, faster than any placed sluice until Tungstensteel.
