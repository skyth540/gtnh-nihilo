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
- Right-click with gravel, sand, dirt and so on to load it. Each slot holds one stack of one kind.
- Right-click with a bucket or cell of water to fill it. An empty one takes the water back.
- Right-click with an empty hand to see what's missing.

Every washed block uses **100 L** of water. Results drop off the far end. Put a hopper or a block there so nothing falls into the void.

The mesh decides what can be found and how fast. See [Meshes](meshes.md) and [What Washes Out](pools.md).

## Tiers

A sluice takes meshes up to its own metal.

{: widths="150,60,70,250" }
| Sluice | Seconds | Tank | Also |
| --- | --- | --- | --- |
| <ItemLink id="gtnhnihilo:sluice:0" showIcon="left" /> | 180 | 4,000 L | Water only. Meshes up to Flint. |
| <ItemLink id="gtnhnihilo:sluice:1" showIcon="left" /> | 100 | 16,000 L | Lava too. Hoppers and pipes can load it. |

Seconds are for one batch with a String Mesh. A finer mesh is faster: a Flint Mesh takes a Wooden Sluice down to 2.4 minutes a block. Sluices are cheap. Build a lot of them.

### Retired sluices

The Steel, Aluminium, Stainless Steel, Titanium and Tungstensteel Sluices are no longer made: from LV the ores come from GregTech's Sifter ([Sifter Veins](sifter_veins.md)). One already placed keeps working as before, with meshes up to Bronze.

### Water without buckets

Every sluice draws water or lava once a second from a Wooden Barrel, Stone Barrel or Crucible beside it or above it. A barrel in the rain keeps a Wooden Sluice going on its own.

### Lava

From Bronze up a sluice can hold lava instead of water, for [Crushed Netherrack and soul sand](pools.md). It holds one fluid at a time. A block that needs the other fluid waits in its slot.

### Results

Results drop off the far end. Put a hopper under it.

## Recipes

<RecipesFor id="gtnhnihilo:sluice:0" handlerName="crafting" limit="1" />
<RecipesFor id="gtnhnihilo:sluice:1" handlerName="crafting" limit="1" />

The [Steam Sluice](../steam/steam_sluice.md) washes 8 blocks at a time on steam, faster than any placed sluice.
