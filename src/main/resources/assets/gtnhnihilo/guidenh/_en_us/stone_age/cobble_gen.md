---
navigation:
  title: Cobble Generator Frame
  parent: /stone_age/stone_age_index.md
  icon: gtnhnihilo:cobble_gen
  position: 30
item_ids:
  - gtnhnihilo:cobble_gen
bindings:
  - {type: "betterquesting", id: "JTllSo5YU7649KTX04RL8w=="}
---

# Cobble Generator Frame

<GameScene interactive={true} width="220" height="170" align="right" wrap="square">
  <ImportStructure src="/assets/scenes/cobble_gen.snbt" />
  <BlockAnnotation pos="3 1 3" color="#FFD24C">The frame</BlockAnnotation>
</GameScene>

Makes cobblestone in the 8 blocks around it. Each spot needs a **lava source block** touching it from outside the 3x3, so lava on all four sides feeds all eight. It refills half a second after you mine it.

## Mining it

Hit the frame from above with a **Tinkers' Construct Hammer**. It breaks all eight at once and the frame stays. Any other tool picks up the frame.
