---
navigation:
  title: Atmospheric Processing Plant
  parent: /void_world/void_world_index.md
  icon: gregtech:gt.blockmachines:17426
  position: 51
item_ids:
  - gregtech:gt.blockmachines:17426
  - gtnhnihilo:freezing_chip
  - gtnhnihilo:tiny_dust
---

# Atmospheric Processing Plant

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

## Dust

Without an atmosphere, dust comes in with the gas: a tiny pile of the surface's dust for every 40,000 L, such as <ItemLink id="gtnhnihilo:tiny_dust" /> on the Moon. It goes into an Output Bus, on the same casings. Without one, or when it's full, the plant stops.

The Space Station, Ross128ba, the Kuiper Belt, Seth and the Mehen Belt have no dust.

## Freezing Upgrade Chip

Right-click the controller with a <ItemLink id="gtnhnihilo:freezing_chip" />. The plant then also freezes the air, or freezes and separates it. A button in its screen switches between them.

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
