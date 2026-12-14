---
navigation:
  title: Ice Plains
  parent: /living/biome_catalysts.md
  icon: gtnhnihilo:biome_catalyst:3
  position: 93
item_ids:
  - gtnhnihilo:biome_catalyst:3
---

# Ice Plains Catalyst

<ItemImage id="gtnhnihilo:biome_catalyst:3" scale="2" />

Turns chunks into Ice Plains on the [Biome Shrine](../biome_shrine.md).

Ring: <ItemImage id="minecraft:ice" /> Ice and <ItemImage id="minecraft:snow" /> Snow Block, half of each, in any order.

<ContentTabs title="Ritual sizes" defaultIndex={0}>
  <Tab title="1 chunk">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/catalyst_ice_plains_1.snbt" />
      <ImportPonder src="/assets/scenes/catalyst_ice_plains_1.json" loop="true" />
    </GameScene>

    8 catalysts and a 5x5 ring: 8 of each block. Changes the shrine's chunk.
  </Tab>
  <Tab title="2x2 chunks">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/catalyst_ice_plains_2.snbt" />
      <ImportPonder src="/assets/scenes/catalyst_ice_plains_2.json" loop="true" />
    </GameScene>

    48 catalysts, the 5x5 ring and a 7x7 ring (12 of each). Changes 2x2 chunks.
  </Tab>
  <Tab title="3x3 chunks">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/catalyst_ice_plains_3.snbt" />
      <ImportPonder src="/assets/scenes/catalyst_ice_plains_3.json" loop="true" />
    </GameScene>

    112 catalysts and rings at 5x5, 7x7 and 9x9 (16 of each). Changes 3x3 chunks.
  </Tab>
</ContentTabs>

## Making it

MV Mixer, with Ordo and Aqua infused dusts. The full list of ingredients is on [Biome Catalysts](../biome_catalysts.md).

<RecipeFor id="gtnhnihilo:biome_catalyst:3" handlerName="mixer" fallbackText="MV Mixer: Reclamation Bone Meal, Ordo and Aqua infused dusts and the biome's blocks." />
