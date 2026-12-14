---
navigation:
  title: Mega Taiga
  parent: /living/biome_catalysts.md
  icon: gtnhnihilo:biome_catalyst:12
  position: 95
item_ids:
  - gtnhnihilo:biome_catalyst:12
---

# Mega Taiga Catalyst

<ItemImage id="gtnhnihilo:biome_catalyst:12" scale="2" />

Turns chunks into Mega Taiga on the [Biome Shrine](../biome_shrine.md).

Ring: <ItemImage id="minecraft:dirt:2" /> Podzol and <ItemImage id="minecraft:log:1" /> Spruce Log, half of each, in any order.

<ContentTabs title="Ritual sizes" defaultIndex={0}>
  <Tab title="1 chunk">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/catalyst_mega_taiga_1.snbt" />
      <ImportPonder src="/assets/scenes/catalyst_mega_taiga_1.json" loop="true" />
    </GameScene>

    8 catalysts and a 5x5 ring: 8 of each block. Changes the shrine's chunk.
  </Tab>
  <Tab title="2x2 chunks">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/catalyst_mega_taiga_2.snbt" />
      <ImportPonder src="/assets/scenes/catalyst_mega_taiga_2.json" loop="true" />
    </GameScene>

    48 catalysts, the 5x5 ring and a 7x7 ring (12 of each). Changes 2x2 chunks.
  </Tab>
  <Tab title="3x3 chunks">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/catalyst_mega_taiga_3.snbt" />
      <ImportPonder src="/assets/scenes/catalyst_mega_taiga_3.json" loop="true" />
    </GameScene>

    112 catalysts and rings at 5x5, 7x7 and 9x9 (16 of each). Changes 3x3 chunks.
  </Tab>
</ContentTabs>

## Making it

MV Mixer, with Terra and Perditio infused dusts. The full list of ingredients is on [Biome Catalysts](../biome_catalysts.md).

<RecipeFor id="gtnhnihilo:biome_catalyst:12" handlerName="mixer" fallbackText="MV Mixer: Reclamation Bone Meal, Terra and Perditio infused dusts and the biome's blocks." />
