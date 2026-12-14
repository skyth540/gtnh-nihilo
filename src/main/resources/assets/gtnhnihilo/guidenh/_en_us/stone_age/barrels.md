---
navigation:
  title: Barrels
  parent: /stone_age/stone_age_index.md
  icon: gtnhnihilo:barrel:0
  position: 70
item_ids:
  - gtnhnihilo:barrel:*
bindings:
  - {type: "betterquesting", id: "vW6pD6iAXV6eSc8Aw117Tg=="}
  - {type: "betterquesting", id: "8a5cvm-gVpmz2LQN7b4gwQ=="}
  - {type: "betterquesting", id: "e9q7tzhyUk-F7Wbe7ScyiA=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAAFQ=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAHew=="}
---

# Barrels

<GameScene interactive={true} width="200" height="140" align="right" wrap="square">
  <ImportStructure src="/assets/scenes/barrels.snbt" />
</GameScene>

A barrel holds 1,000 L of one fluid, or compost, or one finished result. Pipes connect on every side. Hoppers put items in from the top and sides and take results out of the bottom.

| | <ItemLink id="gtnhnihilo:barrel:0" showIcon="left" /> | <ItemLink id="gtnhnihilo:barrel:1" showIcon="left" /> |
| --- | --- | --- |
| Fills in the rain | yes | no |
| Composts | yes | no |
| Holds lava | no | yes |
| Makes stone | no | yes |

## Rain

A Wooden Barrel that can see the sky fills with 20 L of water a second while it rains: a bucket in under a minute.

## Compost

Put plant matter into an empty Wooden Barrel. When it is full it turns into a dirt block after a minute.

| Item | Items to fill it |
| --- | --- |
| Leaves, saplings | 8 |
| Any food | 10 |
| Tall grass, vines, flowers, mushrooms, cactus, pumpkins, melons | 10 |
| Seeds, crops, wheat, sugar cane, eggs, rotten flesh, spider eyes | 13 |

## Mixing

Pour in a fluid, then right-click with an item. Only the fluid it needs is used.

{: widths="80,110,150,70" }
| Fluid | Item | Result | Barrel |
| --- | --- | --- | --- |
| 250 L water | <ItemLink id="gtnhnihilo:dust" /> | Clay block | both |
| 250 L water | Dirt | Mud | both |
| 1,000 L water | Bone meal | 4 limestone | both |
| 1,000 L milk | Dirt | Slime block | both |
| 1,000 L lava | Glowstone dust | 1 netherrack | Stone |
| 250 L lava | Sand | Soul sand | Stone |
| 1,000 L lava | Bone meal | 4 marble | Stone |
| 1,000 L lava | Gravel | 4 basalt | Stone |
| 1,000 L lava | Flint | 4 black granite | Stone |
| 1,000 L lava | Clay ball | 4 red granite | Stone |

Take the result out by hand or with a hopper underneath.

> [!NOTE]
> Barrels don't make obsidian. Put water next to placed lava, like in vanilla.

## Making stone in other dimensions

In the Nether, the End and on planets, a Stone Barrel holding lava makes that place's own stone when you pour the right fluid on top. See [Stone Generation](../stone_generation/stone_generation.md).

## Recipes

<Row gap="6">
<RecipeFor id="gtnhnihilo:barrel:0" handlerName="crafting" />
<RecipeFor id="gtnhnihilo:barrel:1" handlerName="crafting" />
</Row>

&[All barrel recipes in NEI](nei:handler?handlerId=gtnhnihilo.recipe.barrel)
