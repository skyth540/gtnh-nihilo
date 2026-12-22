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
| MV | 1,000 L/s | 10 L/s |
| HV | 4,000 L/s | 40 L/s |
| EV | 16,000 L/s | 160 L/s |
| IV | 64,000 L/s | 640 L/s |
| LuV | 256,000 L/s | 2,560 L/s |
| ZPM | 1,024,000 L/s | 10,240 L/s |
| UV | 4,096,000 L/s | 40,960 L/s |
| UHV | 16,384,000 L/s | 163,840 L/s |

Each tier above is 4x faster again.

## Building it

An Energy Hatch, an Output Hatch and a Maintenance Hatch go on any of the tank's casings. The Energy Hatch must be at least the solenoids' tier.
