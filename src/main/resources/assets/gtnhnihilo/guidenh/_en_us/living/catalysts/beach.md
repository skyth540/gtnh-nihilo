---
navigation:
  title: Beach
  parent: /living/biome_catalysts.md
  icon: gtnhnihilo:biome_catalyst:16
  position: 86
item_ids:
  - gtnhnihilo:biome_catalyst:16
---

# Beach Catalyst

<ItemImage id="gtnhnihilo:biome_catalyst:16" scale="2" />

Turns chunks into Beach on the [Biome Shrine](../biome_shrine.md).

Ring: <ItemImage id="minecraft:sand:0" /> Sand and <ItemImage id="minecraft:water_bucket" /> Water (source), half of each, in any order.

<ContentTabs title="Ritual sizes" defaultIndex={0}>
  <Tab title="1 chunk">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/catalyst_beach_1.snbt" />
      <ImportPonder src="/assets/scenes/catalyst_beach_1.json" loop="true" />
    </GameScene>

    8 catalysts and a 5x5 ring: 8 of each block. Changes the shrine's chunk.
  </Tab>
  <Tab title="2x2 chunks">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/catalyst_beach_2.snbt" />
      <ImportPonder src="/assets/scenes/catalyst_beach_2.json" loop="true" />
    </GameScene>

    48 catalysts, the 5x5 ring and a 7x7 ring (12 of each). Changes 2x2 chunks.
  </Tab>
  <Tab title="3x3 chunks">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/catalyst_beach_3.snbt" />
      <ImportPonder src="/assets/scenes/catalyst_beach_3.json" loop="true" />
    </GameScene>

    112 catalysts and rings at 5x5, 7x7 and 9x9 (16 of each). Changes 3x3 chunks.
  </Tab>
</ContentTabs>

## Making it

MV Mixer, with Terra and Aqua infused dusts. The full list of ingredients is on [Biome Catalysts](../biome_catalysts.md).

<RecipeFor id="gtnhnihilo:biome_catalyst:16" handlerName="mixer" fallbackText="MV Mixer: Reclamation Bone Meal, Terra and Aqua infused dusts and the biome's blocks." />
