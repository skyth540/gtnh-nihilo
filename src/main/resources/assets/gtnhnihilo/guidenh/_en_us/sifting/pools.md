---
navigation:
  title: What Washes Out
  parent: /sifting/sifting_index.md
  icon: minecraft:gravel
  position: 70
bindings:
  - {type: "betterquesting", id: "Lf-P1GjmVEikP2enUtq3oA=="}
  - {type: "betterquesting", id: "xGJQWejLVMiIW8ydgvQ6pg=="}
  - {type: "betterquesting", id: "aFHeD0IfVtaoOZge9BwnSw=="}
  - {type: "betterquesting", id: "BCuFXXmwX9uozO0hktMkpQ=="}
  - {type: "betterquesting", id: "rVkMvl3qUhqMa5ZS8vMBxg=="}
  - {type: "betterquesting", id: "XWuMNaDaWieby_i8uOXqMA=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAB7g=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAADYw=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAADZA=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAACtQ=="}
---

# What Washes Out

Every block a sluice washes rolls each of its drops on its own, so one block can give several things or nothing. Ores come out as GregTech **Raw Ore** (from veins) or **Purified Crushed Ore** (from small ores), never as ore blocks.

NEI has every table with exact chances, one page per mesh:

&[Open the Sluice tables in NEI](nei:handler?handlerId=gtnhnihilo.recipe.sluice)

## In water

<ContentTabs title="Water" defaultIndex={0}>
  <Tab title="Gravel">
    <ItemImage id="minecraft:gravel" scale="2" align="left" />

    Flint (25%) and the first ores. Every other Overworld vein comes from the [Sifter](sifter_veins.md).

    String Mesh:

    <Row gap="2">
      <ItemImage id="gregtech:gt.metaitem.03:5535" />
      <ItemImage id="gregtech:gt.metaitem.03:5538" />
      <ItemImage id="gregtech:gt.metaitem.03:5035" />
      <ItemImage id="gregtech:gt.metaitem.03:5855" />
      <ItemImage id="gregtech:gt.metaitem.03:5871" />
      <ItemImage id="gregtech:gt.metaitem.03:5930" />
      <ItemImage id="gregtech:gt.metaitem.03:5931" />
      <ItemImage id="gregtech:gt.metaitem.03:5817" />
      <ItemImage id="gregtech:gt.metaitem.03:5944" />
    </Row>

    Flint Mesh:

    <Row gap="2">
      <ItemImage id="gregtech:gt.metaitem.03:5032" />
      <ItemImage id="gregtech:gt.metaitem.03:5870" />
      <ItemImage id="gregtech:gt.metaitem.03:5917" />
      <ItemImage id="gregtech:gt.metaitem.03:5086" />
      <ItemImage id="gregtech:gt.metaitem.03:5810" />
    </Row>

    Bronze Mesh:

    <Row gap="2">
      <ItemImage id="gregtech:gt.metaitem.03:5057" />
      <ItemImage id="gregtech:gt.metaitem.03:5824" />
      <ItemImage id="gregtech:gt.metaitem.03:5500" />
    </Row>
  </Tab>
  <Tab title="Sand">
    <ItemImage id="minecraft:sand" scale="2" align="left" />

    Cassiterite sand. The other sand veins come from the [Sifter](sifter_veins.md).

    <Row gap="2">
      <ItemImage id="gregtech:gt.metaitem.03:5937" />
    </Row>
  </Tab>
  <Tab title="Dirt">
    <ItemImage id="minecraft:dirt" scale="2" align="left" />

    Pasture Seeds 20%, saplings 6%, flint, potatoes, carrots, pumpkin and melon seeds, sugar cane. No ores.
  </Tab>
  <Tab title="Rubble">
    <ItemImage id="gtnhnihilo:rubble:0" scale="2" align="left" />

    Chest loot from structures the void never builds. See [Rubble](rubble.md).
  </Tab>
  <Tab title="Twilight Gravel">
    <ItemImage id="gtnhnihilo:twilight_gravel" scale="2" align="left" />

    No sluice pool: the Twilight Forest's veins come from the [Sifter](sifter_veins.md). See [Twilight Gravel](twilight_gravel.md).
  </Tab>
  <Tab title="End and planets">
    <ItemImage id="gtnhnihilo:crushed:2" scale="2" align="left" />

    No sluice pool: Crushed End Stone and crushed planet stone go in the [Sifter](sifter_veins.md). See [Crushed Blocks](crushed_blocks.md).
  </Tab>
</ContentTabs>

## In lava

A Bronze Sluice or better can wash with lava.

<ContentTabs title="Lava" defaultIndex={0}>
  <Tab title="Crushed Netherrack">
    <ItemImage id="gtnhnihilo:crushed:0" scale="2" align="left" />

    Glowstone dust (Flint), nether quartz, sulfur and sphalerite (zinc). The Nether's other veins, cobalt, ardite and firestone come from the [Sifter](sifter_veins.md).

    <Row gap="2">
      <ItemImage id="minecraft:glowstone_dust" />
      <ItemImage id="gregtech:gt.metaitem.03:5522" />
      <ItemImage id="gregtech:gt.metaitem.03:5022" />
      <ItemImage id="gregtech:gt.metaitem.03:5839" />
    </Row>
  </Tab>
  <Tab title="Soul Sand">
    <ItemImage id="minecraft:soul_sand" scale="2" align="left" />

    Nether wart (2%), glowstone dust, glow flower seeds, and the four Natura Nether saplings. Flint Mesh.
  </Tab>
</ContentTabs>
