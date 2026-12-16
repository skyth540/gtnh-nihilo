---
navigation:
  title: Biome Shrine
  parent: /living/living_index.md
  icon: gtnhnihilo:biome_shrine
  position: 80
item_ids:
  - gtnhnihilo:biome_shrine
  - gtnhnihilo:travel_token
bindings:
  - {type: "betterquesting", id: "RbJkYU6AWtSsDgE4rVcbsA=="}
  - {type: "thaumcraft", id: "NIHILO_BIOME_SHRINE"}
categories:
  - thaumcraft
---

# Biome Shrine

<GameScene interactive={true} width="260" height="190">
  <ImportStructure src="/assets/scenes/biome_shrine_ritual.snbt" />
  <ImportPonder src="/assets/scenes/biome_shrine_ritual.json" />
</GameScene>

The <ItemLink id="gtnhnihilo:biome_shrine" /> turns its chunk of the Overworld into another biome. It uses up a <ItemLink id="gtnhnihilo:travel_token" />, <ItemLink id="gtnhnihilo:biome_catalyst:1" />s and a ring of the biome's own blocks. Press play above to watch a ritual.

It only works in the Overworld. Press <kbd>F9</kbd> to see chunk borders.

## Making it

The shrine is infused on a Thaumcraft Runic Matrix, from an Arcane Pedestal. The research, **Biome Shrine**, is in the GTNH Nihilo tab of the Thaumonomicon and needs Infusion.

<RecipeFor id="gtnhnihilo:biome_shrine" fallbackText="Open the Biome Shrine research in the Thaumonomicon." />

The four infused dusts come from the Thaumcraft ores in <ItemLink id="gtnhnihilo:twilight_gravel" />.

## Token of Travel

Every ritual uses up one full <ItemLink id="gtnhnihilo:travel_token" />. A token counts the blocks you walk on the ground while it is in your inventory, up to 1,000. Its bar fills as it counts, and a full token glows. Riding, flying and swimming don't count. You can carry as many tokens as you like, but only one fills at a time: the first one that isn't full.

<RecipeFor id="gtnhnihilo:travel_token" />

## Running a ritual

1. Right-click a full Token of Travel onto the shrine. It sits in the middle and the catalysts float around it.
2. Right-click Biome Catalysts onto the shrine. A click puts on the whole stack in your hand. It holds one kind at a time, up to 8. An empty hand takes the token and the catalysts back.
3. Build a ring around the shrine, at the shrine's height, from the biome's two blocks (see [Biome Catalysts](biome_catalysts.md)): half of each, in any order. A 5x5 ring is 8 of each. A Hologram Projector can build it: right-click the shrine with it to see where each block goes, shift-right-click to place them from your inventory in a symmetrical pattern. Press C in a catalyst's NEI structure preview to copy that biome to your projector. Shift-right-click then also puts the catalysts and a full Token of Travel from your inventory on the shrine. Without that, it builds for the catalysts already on the shrine.
4. Right-click the shrine with any wand. It costs no vis.

The shrine charges for seven seconds. Then it removes the ring one block at a time, with an explosion for each step and lightning in the colors of the ring's two blocks every second step. The catalysts are used up as the ring goes, and the token when the chunk changes. The lightning starts no fires and hurts no one. While it runs, the sky goes dark and lightning strikes all around at the edge of your view. When the ring is gone the chunk changes with a giant lightning bolt on the shrine, and fireworks in the colors of the ring's two blocks burst over its corners and middle.

## What it changes

A ritual changes the chunk the shrine stands in, and only that chunk. It takes 8 catalysts and the 5x5 ring (8 of each block).

The change lasts 7 days of world time (about 2 hours 20 minutes), whether or not the chunk is loaded. Then the chunk goes back to its old biome, with a short thunderstorm. A new ritual on the chunk starts the 7 days again. For a change that lasts, use Witchery's Brew or Rite of Shifting Seasons. A Witchery change made to part of the chunk in the meantime stays.

<GameScene interactive={true} width="260" height="190">
  <ImportStructure src="/assets/scenes/biome_shrine_1.snbt" />
</GameScene>

## Ring blocks

Each biome's two ring blocks are on the [Biome Catalysts](biome_catalysts.md) page, and each catalyst has its own page with its ring in 3D. Hold <kbd>G</kbd> over a catalyst to open it.

Logs count in any direction. Leaves you place yourself never decay. Water must be a source block. Stone, sand and podzol must be the plain block, not a variant. Look up a catalyst in NEI to see its ritual built in 3D, with everything it needs.

> [!WARNING]
> Saving the world or unloading the chunk mid-ritual cancels it. The token and the catalysts stay on the shrine, but ring blocks it already ate are gone.
