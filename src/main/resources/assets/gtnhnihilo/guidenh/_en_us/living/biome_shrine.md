---
navigation:
  title: Biome Shrine
  parent: /living/living_index.md
  icon: gtnhnihilo:biome_shrine
  position: 80
item_ids:
  - gtnhnihilo:biome_shrine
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

The <ItemLink id="gtnhnihilo:biome_shrine" /> turns chunks of the Overworld into another biome. It uses up <ItemLink id="gtnhnihilo:biome_catalyst:1" />s and a ring of the biome's own blocks. Press play above to watch a ritual.

It only works in the Overworld. Press <kbd>F9</kbd> to see chunk borders.

## Making it

The shrine is infused on a Thaumcraft Runic Matrix, from an Arcane Pedestal. The research, **Biome Shrine**, is in the GTNH Nihilo tab of the Thaumonomicon and needs Infusion.

<RecipeFor id="gtnhnihilo:biome_shrine" fallbackText="Open the Biome Shrine research in the Thaumonomicon." />

The four infused dusts come from the Thaumcraft ores in <ItemLink id="gtnhnihilo:twilight_gravel" />.

## Running a ritual

1. Right-click Biome Catalysts onto the shrine. A click puts on the whole stack in your hand. It holds one kind at a time, up to 112. An empty hand takes them back.
2. Build a ring around the shrine, at the shrine's height, from the biome's two blocks (see [Biome Catalysts](biome_catalysts.md)): half of each, in any order. A 5x5 ring is 8 of each. A Hologram Projector can build it: right-click the shrine with it to see where each block goes, shift-right-click to place them from your inventory in a symmetrical pattern. Press C in a catalyst's NEI structure preview to copy that biome and the Rings setting to your projector. Shift-right-click then also puts the catalysts on the shrine. Without that, it builds for the catalysts already on the shrine.
3. Right-click the shrine with any wand. It costs no vis.

The shrine charges for seven seconds. Then it removes the ring one block at a time (two at a time in the bigger rituals), with an explosion for each step and lightning in the colors of the ring's two blocks every second step. The catalysts are used up as the ring goes. The lightning starts no fires and hurts no one. While it runs, the sky goes dark and lightning strikes all around at the edge of your view. When the ring is gone the chunks change, and fireworks in the colors of the ring's two blocks burst over the corners and middle of every changed chunk.

## Bigger rituals

More catalysts and more rings change more chunks. The shrine always runs the biggest ritual it can.

<ContentTabs title="Ritual sizes" defaultIndex={0}>
  <Tab title="1 chunk">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/biome_shrine_1.snbt" />
    </GameScene>

    8 catalysts and a 5x5 ring (8 of each block). Changes the chunk the shrine stands in.
  </Tab>
  <Tab title="2x2 chunks">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/biome_shrine_2.snbt" />
    </GameScene>

    48 catalysts, the 5x5 ring and a 7x7 ring (12 of each block). Changes the shrine's chunk and the three next to it on the side the shrine is closest to.
  </Tab>
  <Tab title="3x3 chunks">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/biome_shrine_3.snbt" />
    </GameScene>

    112 catalysts and rings at 5x5, 7x7 and 9x9 (the 9x9 ring is 16 of each block). Changes the shrine's chunk and the eight around it.
  </Tab>
</ContentTabs>

Bigger rituals cost more per chunk: 12 catalysts a chunk at 2x2 and about 12.4 at 3x3, against 8 for a single chunk.

## Ring blocks

Each biome's two ring blocks are on the [Biome Catalysts](biome_catalysts.md) page, and each catalyst has its own page with its ring in 3D. Hold <kbd>G</kbd> over a catalyst to open it.

Logs count in any direction. Leaves you place yourself never decay. Water must be a source block. Stone, sand and podzol must be the plain block, not a variant. NEI's **Biome Shrine** tab shows the same list.

> [!WARNING]
> Saving the world or unloading the chunk mid-ritual cancels it. The catalysts stay on the shrine, but ring blocks it already ate are gone.
