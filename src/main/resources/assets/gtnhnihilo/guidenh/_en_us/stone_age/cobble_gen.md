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

The frame acts as water for the lava around it. Lava touching it quenches into cobblestone in the 8 blocks around the frame, on its own layer, half a second after a spot is emptied.

Each spot needs a **lava source block** touching it from outside the 3x3. Lava along one side feeds that side's three spots. Lava on all four sides feeds all eight. Flowing lava doesn't count. Lava at the outer corners feeds nothing.

## Mining it

Hit the frame from above with a **Tinkers' Construct Hammer**. Its 3x3 breaks all eight cobblestones at once, the frame stays, and the cobblestone flies to you. Any other tool picks up the frame.

<RecipeFor id="gtnhnihilo:cobble_gen" handlerName="crafting" />
