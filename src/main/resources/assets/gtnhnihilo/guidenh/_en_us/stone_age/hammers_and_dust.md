---
navigation:
  title: Hammers and Dust
  parent: /stone_age/stone_age_index.md
  icon: gtnhnihilo:dust
  position: 80
item_ids:
  - gtnhnihilo:dust
bindings:
  - {type: "betterquesting", id: "XylKbdNUUXqizysa8Mz8zQ=="}
  - {type: "betterquesting", id: "LyzjGZBOWDGvZ7ex5xOp-A=="}
  - {type: "betterquesting", id: "DxU4HJsoVkKlepjKhIQd3g=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAAFA=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAAEQ=="}
---

# Hammers and Dust

## The Flint Hammer

Craft a Flint Hammer from 6 flint and a stick.

<RecipeFor id="gregtech:gt.metatool.01:12" handlerName="crafting" fallbackText="Flint Hammer: 6 flint and a stick." />

## Breaking blocks down

Mine a placed block with any GT hammer and it drops the next block down:

<Row gap="4" alignItems="center">
  <ItemImage id="minecraft:cobblestone" scale="2" />
  <ItemImage id="minecraft:gravel" scale="2" />
  <ItemImage id="minecraft:sand" scale="2" />
  <ItemImage id="gtnhnihilo:dust" scale="2" />
</Row>

Cobblestone, gravel, sand, <ItemLink id="gtnhnihilo:dust" />. The Forge Hammer does the same. Hammers wear out fast at this stage. Make more than one.

Each of these washes out something different in a [sluice](../sifting/pools.md).

## In the crafting grid

| Recipe | Result |
| --- | --- |
| Mortar + cobblestone | 1 Stone Dust |
| Mortar + gravel | Sand |
| 9 Stone Dust | 1 Dust block |

GregTech's own "hammer + cobblestone = gravel" and "mortar + gravel = flint" grid recipes are removed. Get gravel by hammering blocks, and flint from pebbling and the sluice.

## Dust

<BlockImage id="gtnhnihilo:dust" scale="3" align="right" />

Dust is the finest block. It falls like sand.

- In a [sluice](../sifting/sluices.md) it washes out clay, sulfur, saltpeter and Sky Stone Dust.
- In a [barrel](barrels.md) of water it turns into a clay block.
- A Compressor makes it from 9 Stone Dust.
