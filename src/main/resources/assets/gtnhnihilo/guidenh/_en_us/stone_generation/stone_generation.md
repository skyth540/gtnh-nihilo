---
navigation:
  title: Stone Generation
  parent: /index.md
  icon: minecraft:lava_bucket
  position: 73
item_ids:
  - gtnhnihilo:fluid_bucket:*
bindings:
  - {type: "betterquesting", id: "2ZN9EEJqVje-Hu9TRry5ww=="}
  - {type: "betterquesting", id: "o-IYaaSlV4KFRizUOwg8cQ=="}
  - {type: "betterquesting", id: "Lbb3JtR4VwWRyLc58c3cBQ=="}
---

# Stone Generation

Each dimension's stone forms when flowing lava touches that place's own fluid, the way cobblestone forms from lava and water. It only works in that dimension.

| Where | Fluid | Hot fluid | Stone | Fluid used up? |
| --- | --- | --- | --- | --- |
| Anywhere | Water | Lava | Cobblestone, stone | No |
| Nether | Blood (Tinkers'), Hell Blood (Biomes O' Plenty) or Life Essence (Blood Magic) | Lava | Netherrack | No |
| End | Chorus Juice | Lava | End stone | About 12 blocks a bucket |
| Moon | Liquid Helium-3 | Lava | Moon stone | About 8 a bucket |
| Mars, Phobos, Deimos | Chlorobenzene | Lava | Their stone | About 8 |
| Asteroids | Molten Iron | Lava | Asteroid stone | About 8 |
| Ceres, Europa | Salt Water | Lava | Their stone | About 8 |
| Ganymede, Callisto | Liquid Oxygen | Lava | Their stone | About 8 |
| Io | Sulfuric Acid | Molten Lead | Io stone | About 8 |
| Venus | Liquid Carbon Dioxide | Molten Lead | Venus stone | About 8 |
| Mercury | Liquid Helium-3 | Molten Iron | Mercury stone | About 8 |
| Enceladus, Titan | Liquid Methane | Lava | Their stone | About 8 |
| Further out | Most use that body's Void Pump fluid. Horus, Anubis and Maahes use Molten Obsidian. NEI lists each one. | Lava or a molten metal | Their stone | About 8 |

NEI lists every row:

&[In-World Quenching in NEI](nei:handler?handlerId=gtnhnihilo.recipe.stonegen)

## Rules

- Flowing lava makes the stone. A lava **source** block touching the fluid makes obsidian, as in vanilla.
- For End stone and planet stone the fluid must be a **source** block, and it is used up after a few blocks. Water and blood are never used up.
- Outside its own dimension, Chorus Juice acts like water (cobblestone, never used up).
- Sulfuric acid, hydrofluoric acid, chlorobenzene, salt water, extra heavy oil and Unknown Water stay liquid in the Overworld, the Twilight Forest and the Nether (salt water boils in the Nether, like water). There, flowing lava or molten metal touching them makes cobblestone, and they are never used up. On other planets they boil away.
- Molten metals stay liquid anywhere. The liquefied gases only stay liquid on their own body. Anything that boils away still empties the bucket.

## Swimming in them

- **Acids:** hurt, and give Poison, Nausea and Blindness.
- **Chlorobenzene:** Poison and Nausea.
- **Extra heavy oil:** Slowness and Blindness.
- **Unknown Water:** Nausea and Weakness.
- **Salt water:** Hunger.
- **Liquefied gases:** freeze you, and give Slowness. Fluorine and hydrogen sulfide also poison.
- **Molten metals:** burn like lava.

## Where the fluids come from

- **Blood:** Tinkers' smeltery, Biomes O' Plenty, Blood Magic.
- **Chorus Juice:** chorus fruit in a Fluid Extractor, 50 L each (20 fruit a bucket). Grow chorus with [Reclamation Bone Meal](../living/reclamation_bone_meal.md) on end stone.
- **Planet fluids:** a [Void Pump](../void_mining/void_pump.md) on that body. Gases are no use as a block: turn them into a liquid in an HV Vacuum Freezer (1,000 L gas to 1,000 L liquid).

GTNH Nihilo adds buckets and world blocks for the fluids that need them, and seven new fluids: Chorus Juice and Liquid Helium-3, Carbon Dioxide, Hydrogen Sulfide, Carbon Monoxide, Deuterium and Fluorine.

## In a Stone Barrel

A [Stone Barrel](../stone_age/barrels.md) holding lava (or the body's molten metal) makes the stone too: pour the fluid on top. Each block uses 100 L of lava plus 100 L of blood, 83 L of Chorus Juice, or 125 L of a planet fluid. Gases work in the barrel without freezing them first.

## In the Steam Stone Generator

Cobblestone and netherrack can be made in bulk in the [Steam Stone Generator](../steam/steam_stone_generator.md). For stone, smelt the cobblestone.

## In the Rock Breaker and the Boldarnator

On a planet or moon, a Rock Breaker with circuit 8 makes that body's stone. The body's fluid touches one side and its hot fluid another, as for cobblestone, and neither is used up. If the body's fluid is a gas, use its liquid from the Vacuum Freezer, as in the world. It only makes the stone of the world it stands in.

The Boldarnator does the same with circuit 8 and 1 L of each fluid in its input hatches per stone. NEI shows each body's pair under both machines.
