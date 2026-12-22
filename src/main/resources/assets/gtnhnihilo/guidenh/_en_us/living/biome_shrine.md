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

The <ItemLink id="gtnhnihilo:biome_shrine" /> turns its chunk of the Overworld into another biome. It uses up a <ItemLink id="gtnhnihilo:travel_token" />, 8 [Biome Catalysts](biome_catalysts.md) and a ring of the biome's own blocks. <kbd>F9</kbd> shows chunk borders.

Research: <ResearchLink id="NIHILO_BIOME_SHRINE">Biome Shrine</ResearchLink>

## Token of Travel

A ritual needs a full token. It fills as you walk 1,000 blocks with it in your inventory. Riding, flying and swimming don't count. Only one token fills at a time.

## Running a ritual

1. Right-click a full Token of Travel and 8 Biome Catalysts onto the shrine. An empty hand takes them back.
2. Build the ring: 8 of each of the biome's two [ring blocks](biome_catalysts.md), in any order.
3. Right-click the shrine with any wand. It costs no vis.

A Hologram Projector shows the ring on right-click and builds it from your inventory on shift-right-click. Press C in a catalyst's NEI structure preview to copy that biome to the projector. Shift-right-click then puts the token and catalysts on the shrine too.

The ring, the catalysts and the token are used up. The explosions and lightning do no damage.

## What it changes

The change lasts 7 days of world time (about 2 hours 20 minutes), whether or not the chunk is loaded. Another ritual starts the 7 days again. Witchery's Brew and Rite of Shifting Seasons are permanent.

<GameScene interactive={true} width="260" height="190">
  <ImportStructure src="/assets/scenes/biome_shrine_1.snbt" />
</GameScene>

## Ring blocks

Logs count in any direction. Water must be a source block. Stone, sand and podzol must be the plain block, not a variant.

Saving the world or unloading the chunk mid-ritual cancels it. The token and the catalysts stay on the shrine, but ring blocks already taken are gone.
