---
navigation:
  title: Dimensional Peltier
  parent: /index.md
  icon: gregtech:gt.blockmachines:17451
  position: 85
item_ids:
  - gregtech:gt.blockmachines:17450
  - gregtech:gt.blockmachines:17451
  - gregtech:gt.blockmachines:17452
  - gregtech:gt.blockmachines:17453
  - gtnhnihilo:peltier_junction
  - gtnhnihilo:peltier_housing
bindings:
  - {type: "betterquesting", id: "tgAz-Oi4WAKb5cc9_ElYpA=="}
  - {type: "betterquesting", id: "MJwAgRAHW12PQoQoWr6APA=="}
---

# Dimensional Peltier

<GameScene zoom="1" interactive={true} width="200" height="190" align="right" wrap="square">
  <ImportStructureLib controller="gregtech:gt.blockmachines:17451" />
</GameScene>

Free power from the difference in heat between two places. Build one end in each and link them. Two biomes in one dimension work too.

A pair takes about 30 minutes to reach full power. If it stops, it cools down and has to warm up again.

Both ends must be chunk-loaded.

## Linking

Right-click a Generator, or press the link button in an Array's controller screen. Type a name and press + to make a link, then Join it from the other end.

Both machines must belong to the same player or the same ServerUtilities team. A team shares its links, and only the owner, their team and operators can change them. A Generator pairs with a Generator and an Array with an Array. The ends can be different tiers or sizes. An Array pair runs at the weaker end's coils, slices and solenoids.

Leave at least 2 empty chunks between your Peltier machines, including the two ends of a pair. Any closer and both run at half power. Your team's machines count, other players' don't.

## Heat

Heat is the temperature in °F shown top left, after the biome name. Off planets it comes from the biome where the end stands, and drops a little above y 64. A [Biome Shrine](living/biome_shrine.md) can change it.

Planets have their own heat, the same everywhere on them, near their real surface temperature: Venus 872°F, Mercury 333°F, Mars -85°F, Io -202°F, Europa -260°F, Titan -290°F, Pluto -387°F.

| Where | Heat |
| --- | --- |
| Nether, desert, savanna, mesa | 200°F |
| Jungle | 95°F |
| Plains | 80°F |
| Forest | 70°F |
| The End | 50°F |
| Ice plains | 0°F |
| Cold taiga | -50°F |

## Distance

Ends further apart in space count more Heat Difference: 25% more for each rocket tier between them. The Overworld, the Nether, the End and other dimensions outside space all count as tier 1.

| Rocket tier | Places | Against the Overworld |
| --- | --- | --- |
| 1 | Overworld, Nether, End, Moon | x1 |
| 2 | Mars, Phobos, Deimos | x1.25 |
| 3 | Asteroids, Ceres, Callisto, Ganymede, Europa, Ross128b | x1.5 |
| 4 | Venus, Mercury, Io | x1.75 |
| 5 | Titan, Enceladus, Oberon, Miranda | x2 |
| 6 | Proteus, Triton | x2.25 |
| 7 | Pluto, Kuiper Belt, Haumea, Makemake | x2.5 |
| 8 | Other stars | x2.75 |
| 9 | Amun-Ra's planets | x3 |

## Dimensional Peltier Generators (MV, HV, EV)

Each generator of a pair makes its own power: 1 amp at a Heat Difference of 1,000, less in step with a smaller one, times its efficiency.

| Generator | Voltage | Efficiency | At a Heat Difference of 1,000 |
| --- | --- | --- | --- |
| <ItemLink id="gregtech:gt.blockmachines:17452" /> (MV) | 128 | 90% | 115 EU/t |
| <ItemLink id="gregtech:gt.blockmachines:17450" /> (HV) | 512 | 85% | 435 EU/t |
| <ItemLink id="gregtech:gt.blockmachines:17453" /> (EV) | 2,048 | 80% | 1,638 EU/t |

Venus (872°F) against an Overworld ice plains (0°F) is 872 apart, 1,526 with the distance bonus. A generator counts no more than 1,000.

## Dimensional Peltier Array (EV)

A cabinet, 1 to 16 slices and an end cap. The hologram has sliders for the length, coils and solenoids.

- **Cabinet (5 wide, 3 deep):** Peltier Housing with the controller at the bottom middle and the dynamo hatch in the middle of the front. The core block sits inside, behind the dynamo hatch, with a Solenoid Superconductor Coil behind it.
- **Each slice (4 deep):** walls 3 wide and 5 tall round the solenoid line: 14 Thermally Insulated Casings, 14 heating coils, 14 Thermoelectric Interfaces, then an air gap. One side is open; the other is a tall Peltier Housing spine.
- **Plinth and end cap:** Peltier Housing, the end cap round the last solenoid.

One Maintenance Hatch goes on any Peltier Housing. The hotter the pair runs, the more often it needs fixing: twice as often as other machines at a Heat Difference of 150, ten times at 750. Each problem takes 10% off its power.

**Heat Difference** = how far apart the two heats are, times the distance bonus. The Nether (200°F) and the End (50°F) are 150 apart.

Power for the pair = Heat Difference x slices x 10 x coil efficiency EU/t, up to what the solenoids let out.

| Part | Sets | Values |
| --- | --- | --- |
| Core | Nothing, but it needs one to run | Thaumic Relocator, Teleposer, ME Quantum Link Chamber with a Quantum Entangled Singularity inside, or Dimensional Transceiver |
| Heating coils | Efficiency | Cupronickel 5%, Kanthal 10%, Nichrome 15%, TPV 25%, HSS-G 35%, HSS-S 50%, Naquadah 65%, Naquadah Alloy 80%, Trinium 100% |
| Solenoid Superconductor Coils | Most power out (4 amps of their voltage) | MV 512, HV 2,048, EV 8,192, IV 32,768, LuV 131,072, ZPM 524,288 EU/t |

The power is split between the ends that have a dynamo hatch. Put one on only one end to take it all there.

Example: the Nether (200°F) and the End (50°F), Kanthal coils, 4 slices, EV solenoids: 150 x 4 x 10 x 10% = 600 EU/t.
