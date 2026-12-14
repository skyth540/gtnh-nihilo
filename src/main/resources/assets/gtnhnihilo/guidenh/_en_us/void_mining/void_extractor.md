---
navigation:
  title: Void Extractor
  parent: /void_mining/void_mining_index.md
  icon: gregtech:gt.blockmachines:17420
  position: 90
item_ids:
  - gregtech:gt.blockmachines:17420
  - gregtech:gt.blockmachines:17421
  - gregtech:gt.blockmachines:17422
  - gregtech:gt.blockmachines:17423
bindings:
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAADog=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAADow=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAEMA=="}
---

# Void Extractor

<Row gap="4">
  <BlockImage id="gregtech:gt.blockmachines" meta="17420" scale="2" />
  <BlockImage id="gregtech:gt.blockmachines" meta="17421" scale="2" />
  <BlockImage id="gregtech:gt.blockmachines" meta="17422" scale="2" />
  <BlockImage id="gregtech:gt.blockmachines" meta="17423" scale="2" />
</Row>

A single-block machine, LV to EV, that pulls one Raw Ore out of the void at a time. It uses the same ore table as GregTech's Void Miner for the dimension it stands in.

| Tier | Time per ore | Works in |
| --- | --- | --- |
| LV | 10 s | Overworld, Nether, End, Twilight Forest |
| MV | 5 s | Same |
| HV | 2.5 s | Same, and the Moon |
| EV | 1.25 s | Same, and Mars, Phobos, Deimos |

It runs at 16 EU/t at LV. Each tier up uses about four times the power for twice the speed. Further out than Mars you need the [Void Excavator](void_excavator.md).

Look at it with a GT scanner to see how many ores its dimension has, or why it won't run.

&[Every dimension's ore table in NEI](nei:handler?handlerId=gtnhnihilo.recipe.voidores)

<RecipesFor id="gregtech:gt.blockmachines:17420" handlerName="crafting" limit="1" fallbackText="Pumps, motors, circuits, a hull, a cable and a Steel Mesh." />

Higher tiers use that tier's parts and a finer mesh: Aluminium at MV, Stainless Steel at HV, Titanium at EV.
