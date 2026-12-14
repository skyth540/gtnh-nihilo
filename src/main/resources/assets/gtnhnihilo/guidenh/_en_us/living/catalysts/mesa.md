---
navigation:
  title: Mesa
  parent: /living/biome_catalysts.md
  icon: gtnhnihilo:biome_catalyst:15
  position: 87
item_ids:
  - gtnhnihilo:biome_catalyst:15
---

# Mesa Catalyst

<ItemImage id="gtnhnihilo:biome_catalyst:15" scale="2" />

Turns chunks into Mesa on the [Biome Shrine](../biome_shrine.md).

Ring: <ItemImage id="minecraft:hardened_clay" /> Hardened Clay and <ItemImage id="minecraft:stained_hardened_clay:1" /> Stained Clay (any color), half of each, in any order.

<ContentTabs title="Ritual sizes" defaultIndex={0}>
  <Tab title="1 chunk">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/catalyst_mesa_1.snbt" />
      <ImportPonder src="/assets/scenes/catalyst_mesa_1.json" loop="true" />
    </GameScene>

    8 catalysts and a 5x5 ring: 8 of each block. Changes the shrine's chunk.
  </Tab>
  <Tab title="2x2 chunks">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/catalyst_mesa_2.snbt" />
      <ImportPonder src="/assets/scenes/catalyst_mesa_2.json" loop="true" />
    </GameScene>

    48 catalysts, the 5x5 ring and a 7x7 ring (12 of each). Changes 2x2 chunks.
  </Tab>
  <Tab title="3x3 chunks">
    <GameScene interactive={true} width="260" height="190">
      <ImportStructure src="/assets/scenes/catalyst_mesa_3.snbt" />
      <ImportPonder src="/assets/scenes/catalyst_mesa_3.json" loop="true" />
    </GameScene>

    112 catalysts and rings at 5x5, 7x7 and 9x9 (16 of each). Changes 3x3 chunks.
  </Tab>
</ContentTabs>

## Making it

MV Mixer, with Terra and Ignis infused dusts. The full list of ingredients is on [Biome Catalysts](../biome_catalysts.md).

<RecipeFor id="gtnhnihilo:biome_catalyst:15" handlerName="mixer" fallbackText="MV Mixer: Reclamation Bone Meal, Terra and Ignis infused dusts and the biome's blocks." />
