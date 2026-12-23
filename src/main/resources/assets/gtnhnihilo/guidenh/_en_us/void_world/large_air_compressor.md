---
navigation:
  title: Large Air Compressor
  parent: /void_world/void_world_index.md
  icon: gregtech:gt.blockmachines:17426
  position: 51
item_ids:
  - gregtech:gt.blockmachines:17426
  - gtnhnihilo:freezing_chip
---

# Large Air Compressor

Takes in the [air](dimension_air.md) of the dimension it stands in. Its solenoids set the speed, and it uses 1 A of their tier.

<GameScene zoom="1.3" interactive={true} width="260" height="210">
  <ImportStructureLib controller="gregtech:gt.blockmachines:17426" />
</GameScene>

| Solenoids | Air | Without an atmosphere |
| --- | --- | --- |
| ZPM | 4 million L/s | 40,000 L/s |
| UV | 16 million L/s | 160,000 L/s |
| UHV | 64 million L/s | 640,000 L/s |
| UEV | 256 million L/s | 2.56 million L/s |

Each tier above is 4x faster again. Solenoids below ZPM are too weak.

## Building it

An Energy Hatch, an Output Hatch and a Maintenance Hatch go on any **Advanced Iridium Plated Machine Casing**. The Energy Hatch must be at least the solenoids' tier.

## Freezing Upgrade Chip

Right-click the controller with a <ItemLink id="gtnhnihilo:freezing_chip" />. The compressor then also freezes the air, or freezes and separates it. A button in its screen switches between them.

| Makes | Power |
| --- | --- |
| Air | 1 A |
| Frozen air | 8 A |
| Separated gases | 16 A |

These blocks have to be replaced:

| Part | Block |
| --- | --- |
| Cylinders | 24 Neutronium Compressor Casings |
| Cooler | 12 Fridge Casings |
| Pipe | 10 Coolant Ducts |

Separated gases need an Output Hatch each, or one Output Hatch (ME) for all of them.
