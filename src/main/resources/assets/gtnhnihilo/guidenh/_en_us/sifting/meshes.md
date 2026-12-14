---
navigation:
  title: Meshes
  parent: /sifting/sifting_index.md
  icon: gtnhnihilo:mesh:4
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
  <ItemImage id="gtnhnihilo:mesh:2" scale="2" />
  <ItemImage id="gtnhnihilo:mesh:3" scale="2" />
  <ItemImage id="gtnhnihilo:mesh:4" scale="2" />
  <ItemImage id="gtnhnihilo:mesh:5" scale="2" />
  <ItemImage id="gtnhnihilo:mesh:6" scale="2" />
  <ItemImage id="gtnhnihilo:mesh:7" scale="2" />
  <ItemImage id="gtnhnihilo:mesh:8" scale="2" />
</Row>

The mesh in a sluice decides three things:

1. **What can be found.** Every drop has a lowest mesh. With a coarser mesh it never shows up.
2. **How often.** Each step finer than a drop's lowest mesh finds it 5% more often (5% of its base chance).
3. **How fast.** Each step finer washes 25% faster. A Tungstensteel Mesh washes three times as fast as a Twig Mesh.

Meshes never wear out. A sluice takes meshes up to its own metal. Twig, String and Iron all fit the Wooden Sluice.

## Which mesh finds which ore

An ore's mesh follows the pickaxe level GregTech gives it:

| Mesh | Ores |
| --- | --- |
| Twig | Coal, copper, brown limonite, and anything a stone pickaxe mines |
| String | Iron, magnetite, gold, redstone |
| Iron | Tin, cassiterite, diamond, and most others |
| Bronze | Ores that need a bronze pickaxe |
| Steel | Ores that need a steel pickaxe; Sky Stone Dust from Dust |
| Aluminium | The hardest ores |

Small ores need one mesh less than their vein ore. Planet stone has its own minimum: see [Crushed Blocks](crushed_blocks.md).

## Recipes

<RecipeFor id="gtnhnihilo:mesh:0" handlerName="crafting" />

<RecipeFor id="gtnhnihilo:mesh:1" handlerName="crafting" />

<RecipeFor id="gtnhnihilo:mesh:2" handlerName="crafting" />

From Bronze up, meshes come from the Assembler: 16 fine wire and 4 rods of the metal, programmed circuit 9.

<RecipeFor id="gtnhnihilo:mesh:3" handlerName="assembler" />

| Mesh | Assembler voltage |
| --- | --- |
| Bronze, Steel | LV |
| Aluminium | MV |
| Stainless Steel | HV |
| Titanium | EV |
| Tungstensteel | IV |
