---
navigation:
  title: Large Air Compressor
  parent: /void_world/void_world_index.md
  icon: gregtech:gt.blockmachines:17426
  position: 51
item_ids:
  - gregtech:gt.blockmachines:17426
---

# Large Air Compressor

<GameScene zoom="3" interactive={true} width="240" height="240" align="right" wrap="square">
  <ImportStructureLib controller="gregtech:gt.blockmachines:17426" />
</GameScene>

Takes in the [air](dimension_air.md) of the dimension it stands in. Its solenoids set the speed, and it uses 1 A of their tier.

| Solenoids | Air | Without an atmosphere |
| --- | --- | --- |
| ZPM | 4 million L/s | 40,000 L/s |
| UV | 16 million L/s | 160,000 L/s |
| UHV | 64 million L/s | 640,000 L/s |
| UEV | 256 million L/s | 2.56 million L/s |

Each tier above is 4x faster again. Solenoids below ZPM are too weak.

## Building it

An Energy Hatch, an Output Hatch and a Maintenance Hatch go on any **Advanced Iridium Plated Machine Casing**. The Energy Hatch must be at least the solenoids' tier.
