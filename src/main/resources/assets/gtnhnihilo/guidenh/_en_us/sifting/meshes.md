---
navigation:
  title: Meshes
  parent: /sifting/sifting_index.md
  icon: gtnhnihilo:mesh:3
  position: 80
item_ids:
  - gtnhnihilo:mesh:*
bindings:
  - {type: "betterquesting", id: "WWWtdlyHX_y4HVw6j1jeLA=="}
  - {type: "betterquesting", id: "up0QTBVJX4-Mt35DlXMGkA=="}
  - {type: "betterquesting", id: "91YmojVyXeCfWv8jItaZ7g=="}
---

# Meshes

<Row gap="2">
  <ItemImage id="gtnhnihilo:mesh:0" scale="2" />
  <ItemImage id="gtnhnihilo:mesh:1" scale="2" />
  <ItemImage id="gtnhnihilo:mesh:3" scale="2" />
</Row>

The mesh in a sluice decides three things:

1. **What can be found.** Every drop has a lowest mesh. With a coarser mesh it never shows up.
2. **How often.** Each step finer than a drop's lowest mesh finds it 5% more often (5% of its base chance).
3. **How fast.** Each step finer washes 25% faster.

Meshes never wear out. String and Flint fit the Wooden Sluice; Bronze needs the Bronze Sluice.

## Which mesh finds which ore

| Mesh | Ores |
| --- | --- |
| String | Coal, copper, brown limonite, salt |
| Flint | Iron, magnetite, gold, redstone, glowstone |
| Bronze | Tin, cassiterite, diamond, nether quartz |

Small ores need one mesh less than their vein ore. Every other ore comes from GregTech's Sifter from LV: see [Sifter Veins](sifter_veins.md).

Steel and finer meshes are no longer made. One you already have works as a Bronze Mesh.

## Recipes

<RecipeFor id="gtnhnihilo:mesh:0" handlerName="crafting" />

<RecipeFor id="gtnhnihilo:mesh:1" handlerName="crafting" />

<RecipeFor id="gtnhnihilo:mesh:3" handlerName="crafting" />
